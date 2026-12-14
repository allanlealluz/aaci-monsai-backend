package com.senai.monsai.infrastructure;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * Garante que a migração Flyway cria um schema compatível com o mapeamento JPA.
 *
 * Roda o Flyway sobre H2 em modo PostgreSQL e deixa o Hibernate validar o schema
 * (ddl-auto=validate). Assim, qualquer divergência entre V1__initial_schema.sql
 * e as entidades quebra o build antes de chegar em produção.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:monsaiflyway;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.show-sql=false",
        "monsai.mqtt.auto-startup=false"
})
class FlywayMigrationIT {

    @Test
    @DisplayName("Migração Flyway cria schema compatível com as entidades JPA")
    void schemaDeveSerValido() {
        // Se o contexto sobe, o Flyway aplicou as migrações e o Hibernate validou o schema.
    }
}
