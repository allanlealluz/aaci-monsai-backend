package com.senai.monsai.infrastructure.config;

import com.senai.monsai.domain.entity.Usuario;
import com.senai.monsai.domain.enums.TipoUsuario;
import com.senai.monsai.domain.repository.UsuarioRepository;
import com.senai.monsai.infrastructure.config.properties.AdminProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria o super admin inicial apenas no profile de desenvolvimento.
 * Em produção o usuário deve ser criado por um processo controlado
 * (ex.: migração/seed com credenciais injetadas por secret manager).
 */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class AdminBootstrap implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties adminProperties;

    @Override
    public void run(String... args) {
        String email = adminProperties.email();
        String password = adminProperties.password();

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.info("AdminBootstrap desabilitado: configure MONSAI_ADMIN_EMAIL e MONSAI_ADMIN_PASSWORD.");
            return;
        }

        if (usuarioRepository.findByEmail(email).isPresent()) {
            log.info("Super admin {} já existe; bootstrap ignorado.", email);
            return;
        }

        Usuario superAdmin = new Usuario();
        superAdmin.setNome("Super Admin Monsai");
        superAdmin.setEmail(email);
        superAdmin.setSenha(passwordEncoder.encode(password));
        superAdmin.setTipo(TipoUsuario.SUPER_ADMIN);
        superAdmin.setAtivo(true);
        usuarioRepository.save(superAdmin);

        log.info("Super admin inicial criado para o e-mail {}.", email);
    }
}
