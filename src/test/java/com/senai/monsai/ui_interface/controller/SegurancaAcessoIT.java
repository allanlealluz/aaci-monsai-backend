package com.senai.monsai.ui_interface.controller;

import com.senai.monsai.domain.entity.Usuario;
import com.senai.monsai.domain.enums.TipoUsuario;
import com.senai.monsai.domain.repository.UsuarioRepository;
import com.senai.monsai.infrastructure.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S2D5 - acesso sem autenticacao.
 *
 * Objetivo: provar que GET /idosos sem header Authorization nao devolve 200.
 * O teste de contexto completo usa o perfil "test" (H2 em memoria),
 * igual a AsiloControllerIT.
 *
 * Achado (ver output/estudos/2026-12-26-s2d5.md): antes da correcao,
 * o comportamento real era 403 (SecurityConfig nao definia
 * authenticationEntryPoint). Foi adicionado o entry point
 * (HttpStatusEntryPoint -> 401) e tokens malformados
 * ("Bearer xyz") passam a ser tratados como nao autenticados,
 * tambem retornando 401 na rota protegida.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaAcessoIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtService jwtService;

    private String tokenGestor;
    private String tokenAdmin;

    @BeforeEach
    void setup() {
        usuarioRepository.deleteAll();

        // Usuario com perfil que tem acesso a GET /idosos (lista de idosos do seu asilo)
        Usuario gestor = Usuario.builder()
                .nome("Gestor Acesso")
                .email("gestor@monsai.com")
                .cpf("11122233344")
                .senha("senha123")
                .tipo(TipoUsuario.GESTOR)
                .ativo(true)
                .build();
        usuarioRepository.save(gestor);
        tokenGestor = jwtService.generateToken(gestor.getEmail(), "ROLE_GESTOR");

        // Usuario autenticado, porém sem a role exigida pelo @PreAuthorize de GET /idosos
        Usuario admin = Usuario.builder()
                .nome("Admin Acesso")
                .email("admin@monsai.com")
                .cpf("99988877766")
                .senha("senha123")
                .tipo(TipoUsuario.ADMIN)
                .ativo(true)
                .build();
        usuarioRepository.save(admin);
        tokenAdmin = jwtService.generateToken(admin.getEmail(), "ROLE_ADMIN");
    }

    @Test
    @DisplayName("GET /idosos sem token deve ser 401")
    void semTokenDeveRetornar401() throws Exception {
        mockMvc.perform(get("/idosos"))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /idosos com token invalido (Bearer xyz)")
    void tokenInvalido() throws Exception {
        mockMvc.perform(get("/idosos")
                        .header("Authorization", "Bearer xyz"))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /idosos com token valido do GESTOR deve retornar 200")
    void tokenValidoGestaoDeveRetornar200() throws Exception {
        mockMvc.perform(get("/idosos")
                        .header("Authorization", "Bearer " + tokenGestor))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /idosos com token valido do ADMIN deve retornar 403 (perfil sem permissao)")
    void tokenValidoAdminDeveRetornar403() throws Exception {
        mockMvc.perform(get("/idosos")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andDo(print())
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /actuator/health sem token deve retornar 200 (rota publica)")
    void rotaPublicaSemTokenDeveRetornar200() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andDo(print())
                .andExpect(status().isOk());
    }
}
