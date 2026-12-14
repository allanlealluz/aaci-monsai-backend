-- Schema inicial do Monsai (equivalente as entidades JPA atuais).
-- Em producao o schema e evoluido apenas por migracoes versionadas (Flyway).

CREATE TABLE asilo (
    asilo_id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(255),
    cnpj VARCHAR(255) NOT NULL UNIQUE,
    endereco VARCHAR(255),
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE usuario (
    usuario_id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(255),
    cpf VARCHAR(255),
    email VARCHAR(255) UNIQUE,
    senha VARCHAR(255),
    tipo VARCHAR(255),
    asilo_id BIGINT REFERENCES asilo (asilo_id),
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE dispositivo (
    dispositivo_id VARCHAR(255) PRIMARY KEY,
    serial VARCHAR(255) NOT NULL UNIQUE,
    nivel_bateria INTEGER,
    status_dispositivo VARCHAR(255),
    ultimo_contato TIMESTAMP
);

CREATE TABLE idoso (
    idoso_id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(255),
    cpf VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(255),
    asilo_id BIGINT NOT NULL REFERENCES asilo (asilo_id),
    dispositivo_id VARCHAR(255) UNIQUE REFERENCES dispositivo (dispositivo_id),
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE sensor (
    id BIGSERIAL PRIMARY KEY,
    tipo VARCHAR(255),
    dispositivo_dispositivo_id VARCHAR(255) REFERENCES dispositivo (dispositivo_id)
);

CREATE TABLE faixa_referencia (
    id BIGSERIAL PRIMARY KEY,
    idoso_id BIGINT UNIQUE REFERENCES idoso (idoso_id),
    min_bpm INTEGER,
    max_bpm INTEGER,
    min_temp DOUBLE PRECISION,
    max_temp DOUBLE PRECISION
);

CREATE TABLE mensagens_telemetria (
    id BIGSERIAL PRIMARY KEY,
    dispositivo_id VARCHAR(255) NOT NULL REFERENCES dispositivo (dispositivo_id),
    frequencia_cardiaca INTEGER,
    temperatura DOUBLE PRECISION,
    queda_detectada BOOLEAN,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    data_hora_evento TIMESTAMP,
    data_recebimento TIMESTAMP
);

CREATE TABLE auditoria_faixa (
    id BIGSERIAL PRIMARY KEY,
    idoso_id BIGINT,
    usuario_nome VARCHAR(255),
    data_alteracao TIMESTAMP,
    campo_alterado VARCHAR(255),
    valor_antigo VARCHAR(255),
    valor_novo VARCHAR(255)
);

CREATE TABLE alerta (
    alerta_id UUID PRIMARY KEY,
    idoso_id BIGINT NOT NULL REFERENCES idoso (idoso_id),
    data_hora TIMESTAMP NOT NULL,
    visto BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE alerta_motivos (
    alerta_id UUID NOT NULL REFERENCES alerta (alerta_id) ON DELETE CASCADE,
    motivo VARCHAR(255) NOT NULL
);

CREATE TABLE usuario_idoso (
    usuario_id BIGINT NOT NULL REFERENCES usuario (usuario_id),
    idoso_id BIGINT NOT NULL REFERENCES idoso (idoso_id),
    PRIMARY KEY (usuario_id, idoso_id)
);

CREATE INDEX idx_mensagens_telemetria_dispositivo ON mensagens_telemetria (dispositivo_id);
CREATE INDEX idx_alerta_idoso ON alerta (idoso_id);
CREATE INDEX idx_alerta_data_hora ON alerta (data_hora DESC);
CREATE INDEX idx_idoso_asilo ON idoso (asilo_id);
CREATE INDEX idx_usuario_asilo ON usuario (asilo_id);
