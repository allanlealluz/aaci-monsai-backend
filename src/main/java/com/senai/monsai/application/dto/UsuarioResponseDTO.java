package com.senai.monsai.application.dto;

import com.senai.monsai.domain.entity.Usuario;
import com.senai.monsai.domain.enums.TipoUsuario;

public record UsuarioResponseDTO(
        Long id,
        String nome,
        String email,
        String cpf,
        TipoUsuario tipo,
        AsiloResumo asilo,
        boolean ativo
) {

    /**
     * Referência resumida do asilo. Mantém o formato aninhado (asilo.id / asilo.nome)
     * esperado pelo frontend, sem expor a entidade JPA completa.
     */
    public record AsiloResumo(Long id, String nome) {}

    public static UsuarioResponseDTO from(Usuario usuario) {
        return new UsuarioResponseDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getCpf(),
                usuario.getTipo(),
                usuario.getAsilo() != null
                        ? new AsiloResumo(usuario.getAsilo().getId(), usuario.getAsilo().getNome())
                        : null,
                usuario.isAtivo()
        );
    }
}
