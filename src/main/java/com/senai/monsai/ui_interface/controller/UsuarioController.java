package com.senai.monsai.ui_interface.controller;

import com.senai.monsai.application.dto.AtualizarSenhaDTO;
import com.senai.monsai.application.dto.IdosoResponseDTO;
import com.senai.monsai.application.dto.UsuarioCreateDTO;
import com.senai.monsai.application.dto.UsuarioResponseDTO;
import com.senai.monsai.application.dto.UsuarioUpdateDTO;
import com.senai.monsai.application.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuários", description = "Gestão de Gestores, Funcionários, Familiares e vínculos com Idosos")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @PostMapping
    @Operation(summary = "Criar um novo Usuário", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'GESTOR')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Usuário criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Erro de validação nos dados enviados"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (Apenas Gestores/Admins podem criar)"),
            @ApiResponse(responseCode = "409", description = "Conflito: CPF ou E-mail já cadastrados")
    })
    public ResponseEntity<UsuarioResponseDTO> criarUsuario(@Valid @RequestBody UsuarioCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(UsuarioResponseDTO.from(usuarioService.criarUsuario(dto)));
    }

    @GetMapping
    @Operation(summary = "Listar todos os usuários", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'GESTOR')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    public ResponseEntity<List<UsuarioResponseDTO>> listarUsuarios() {
        List<UsuarioResponseDTO> usuarios = usuarioService.listarTodos()
                .stream()
                .map(UsuarioResponseDTO::from)
                .toList();
        return ResponseEntity.ok(usuarios);
    }

    @PatchMapping("/{id}/senha")
    @Operation(summary = "Atualizar a senha de um usuário", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'GESTOR', 'FAMILIAR', 'CUIDADOR', 'ENFERMEIRO')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Senha atualizada com sucesso (Sem conteúdo de retorno)"),
            @ApiResponse(responseCode = "400", description = "Erro de validação nos dados enviados"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado pelo ID fornecido")
    })
    public ResponseEntity<Void> atualizarSenha(@PathVariable Long id,
                                               @Valid @RequestBody AtualizarSenhaDTO dto) {
        usuarioService.atualizarSenha(id, dto);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{idUsuario}/idosos/{idIdoso}")
    @Operation(summary = "Vincular um idoso a um usuário (Enfermeiro/Cuidador/Familiar)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'GESTOR')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Idoso vinculado com sucesso (Sem conteúdo de retorno)"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Usuário ou Idoso não encontrado")
    })
    public ResponseEntity<Void> vincularIdoso(@PathVariable Long idUsuario,
                                              @PathVariable Long idIdoso) {
        usuarioService.vincularIdoso(idUsuario, idIdoso);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{idUsuario}/idosos/{idIdoso}")
    @Operation(summary = "Desvincular um idoso de um usuário", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'GESTOR')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Idoso desvinculado com sucesso (Sem conteúdo de retorno)"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Usuário ou Idoso não encontrado")
    })
    public ResponseEntity<Void> desvincularIdoso(@PathVariable Long idUsuario,
                                                 @PathVariable Long idIdoso) {
        usuarioService.desvincularIdoso(idUsuario, idIdoso);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Inativar um usuário (Demissão/Desligamento)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'GESTOR')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Usuário inativado com sucesso (Sem conteúdo de retorno)"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado pelo ID fornecido")
    })
    public ResponseEntity<Void> inativarUsuario(@PathVariable Long id) {
        usuarioService.inativarUsuario(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{idUsuario}/idosos")
    @Operation(summary = "Listar idosos vinculados a um usuário específico", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'GESTOR', 'FAMILIAR', 'CUIDADOR', 'ENFERMEIRO')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de idosos retornada com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<List<IdosoResponseDTO>> listarIdososVinculados(@PathVariable Long idUsuario) {
        List<IdosoResponseDTO> idosos = usuarioService.listarIdososVinculados(idUsuario)
                .stream()
                .map(IdosoResponseDTO::from)
                .toList();
        return ResponseEntity.ok(idosos);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar um usuário pelo ID", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'GESTOR')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Usuário encontrado com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<UsuarioResponseDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(UsuarioResponseDTO.from(usuarioService.buscarPorId(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar dados cadastrais do usuário", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'GESTOR')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Usuário atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Erro de validação nos dados enviados"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<UsuarioResponseDTO> atualizarDados(@PathVariable Long id,
                                                             @Valid @RequestBody UsuarioUpdateDTO dto) {
        return ResponseEntity.ok(UsuarioResponseDTO.from(usuarioService.atualizarDados(id, dto)));
    }
}
