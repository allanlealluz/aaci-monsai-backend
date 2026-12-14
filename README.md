# Monsai — Backend IoT para Monitoramento de Idosos

<p align="center">
  API de monitoramento em tempo real para pulseiras IoT: ingestão de telemetria via MQTT/HTTP,
  análise de sinais vitais, alertas persistidos e gestão multi-tenant de asilos.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Spring%20Boot-4.0.2-6DB33F?style=for-the-badge&logo=springboot&logoColor=white"/>
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white"/>
  <img src="https://img.shields.io/badge/PostgreSQL-18-4169E1?style=for-the-badge&logo=postgresql&logoColor=white"/>
  <img src="https://img.shields.io/badge/MQTT-Mosquitto-660066?style=for-the-badge&logo=mqtt&logoColor=white"/>
  <img src="https://img.shields.io/badge/Auth-JWT%20%2B%20Device%20Key-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white"/>
  <img src="https://img.shields.io/badge/API-OpenAPI-85EA2D?style=for-the-badge&logo=swagger&logoColor=black"/>
</p>

---

## Sobre o projeto

O **Monsai** é uma plataforma de monitoramento de idosos baseada em pulseiras IoT. As pulseiras enviam
telemetria (frequência cardíaca, temperatura, detecção de queda, localização e bateria) para a API, que:

- valida o dispositivo e o vínculo com o idoso;
- persiste o histórico de leituras;
- gera alertas quando os sinais saem da faixa de referência;
- disponibiliza leitura em tempo real e gestão de alertas;
- aplica isolamento por asilo (multi-tenant) em todos os acessos.

O projeto começou como um trabalho acadêmico do SENAI e foi evoluído para uma base de portfólio,
com foco em segurança, qualidade de código, observabilidade e deploy reprodutível.

---

## Da versão alpha ao `main`

A versão original está preservada na tag **`v0.1-alpha`** e no branch **`alpha`**. O branch `main`
recebeu uma modernização completa, sem reescrever a história do repositório:

| Área | `v0.1-alpha` | `main` |
| --- | --- | --- |
| Configuração | `application.properties` com valores fixos | YAML + profiles `dev`/`prod` + variáveis de ambiente |
| Schema do banco | `ddl-auto=create` | Flyway versionado + `ddl-auto=validate` |
| Segredos | JWT e senhas hardcoded | Externos (env/secret manager) e validação do tamanho da chave JWT |
| Ingestão IoT | Endpoint público | Header `X-Device-Api-Key` com comparação em tempo constante |
| Alertas | Cache estático em memória | Entidade `Alerta` persistida + endpoints de consulta e marcação de visto |
| Multi-tenant | `buscarPorSerial` vazava dados entre asilos | Validação de fronteira por asilo |
| Respostas da API | Entidades JPA expostas | DTOs de resposta (`IdosoResponseDTO`, `UsuarioResponseDTO`, etc.) |
| Erros | Stack trace e mensagem do banco vazando | RFC 7807 `ProblemDetail` + log interno |
| JWT | Unidade de expiração inconsistente | Expiração em segundos, validada na inicialização |
| CORS | `@CrossOrigin` duplicado por controller | Configuração centralizada e parametrizada |
| Testes | Testes misturados e quebrados | Unitários (Surefire) + integração (Failsafe) + validação da migração |
| Logs | `System.out.println` | SLF4J com níveis por profile |
| Deploy | Sem compose e container como root | Dockerfile non-root, Docker Compose e `render.yaml` |
| Bootstrap | Admin com senha fixa | Super admin criado apenas em `dev`, via env |

---

## Arquitetura

```text
┌──────────────┐        MQTT        ┌────────────────────┐
│  Pulseiras   │ ─────────────────▶ │  Mosquitto Broker  │
│  IoT         │                    └─────────┬──────────┘
└──────┬───────┘                              │
       │ HTTP (X-Device-Api-Key)              │ MQTT inbound
       ▼                                      ▼
┌─────────────────────────────────────────────────────────┐
│                   Monsai Backend (API)                  │
│                                                         │
│  ui_interface/controller  →  application/service        │
│  infrastructure/security  →  domain/entity + repository │
│                                                         │
│  JWT (usuários) · Device API Key (telemetria) · CORS     │
└───────────────────────────┬─────────────────────────────┘
                            │ Flyway + JPA
                            ▼
                   ┌──────────────────┐
                   │    PostgreSQL    │
                   └──────────────────┘
```

### Camadas

- **`domain`** — entidades, enums, exceções de negócio e repositórios Spring Data.
- **`application`** — DTOs, serviços transacionais e regras de negócio.
- **`infrastructure`** — segurança, MQTT, propriedades tipadas e configurações.
- **`ui_interface`** — controllers REST, documentação OpenAPI e tratamento global de erros.

---

## Stack

| Tecnologia | Uso |
| --- | --- |
| Java 21 + Spring Boot 4 | API REST e injeção de dependências |
| Spring Security + JWT | Autenticação stateless de usuários |
| Spring Data JPA + Hibernate | Persistência |
| PostgreSQL 18 | Banco relacional |
| Flyway | Versionamento do schema |
| Spring Integration MQTT | Consumo de telemetria |
| Bean Validation | Validação dos contratos de entrada |
| springdoc OpenAPI | Swagger UI |
| JUnit 5 + Mockito + AssertJ | Testes unitários e de integração |
| Docker + Docker Compose | Ambiente local e deploy |
| GitHub Actions | CI (`./mvnw verify`) |

---

## Como rodar

### Pré-requisitos

- Java 21
- Docker e Docker Compose (para o caminho mais rápido)
- Maven não é necessário: use o wrapper `./mvnw`

### Opção 1 — Tudo com Docker Compose (recomendado)

```bash
cp .env.example .env
docker compose up --build
```

Serviços disponíveis:

| Serviço | URL |
| --- | --- |
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| Health | http://localhost:8080/actuator/health |
| PostgreSQL | `localhost:5432` (banco `monsai`) |
| MQTT | `localhost:1883` |

Na primeira subida, o profile `dev` cria o super admin configurado em `MONSAI_ADMIN_*`
(no compose: `admin@monsai.local` / `admin123`).

### Opção 2 — Banco e broker no Docker, API local

```bash
docker compose up -d db mqtt
cp .env.example .env
./mvnw spring-boot:run
```

### Opção 3 — Testes

```bash
./mvnw test       # testes unitários (Surefire)
./mvnw verify     # unitários + integração (Failsafe) + validação do Flyway
```

Os testes usam H2 em memória. O `FlywayMigrationIT` aplica a migração real sobre H2 em modo
PostgreSQL e deixa o Hibernate validar o schema (`ddl-auto=validate`), garantindo que a migração
e as entidades não divergem.

---

## Configuração

Toda a configuração sensível vem de variáveis de ambiente. Veja `.env.example`.

| Variável | Obrigatória em prod | Descrição |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | sim | `dev` ou `prod` |
| `PORT` | não | Porta HTTP (padrão `8080`) |
| `SPRING_DATASOURCE_URL` | sim | URL JDBC do PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | sim | Usuário do banco |
| `SPRING_DATASOURCE_PASSWORD` | sim | Senha do banco |
| `SECURITY_JWT_SECRET` | sim | Segredo HS256 com **pelo menos 32 bytes** |
| `SECURITY_JWT_EXPIRATION_SECONDS` | não | Expiração do token em segundos (padrão `86400`) |
| `MONSAI_DEVICE_API_KEY` | sim | Chave enviada pelas pulseiras em `X-Device-Api-Key` |
| `MONSAI_CORS_ALLOWED_ORIGINS` | sim | Origens permitidas, separadas por vírgula |
| `MONSAI_ADMIN_EMAIL` / `MONSAI_ADMIN_PASSWORD` | não | Bootstrap do super admin (apenas `dev`) |
| `MQTT_BROKER_URL` | sim | Ex.: `tcp://localhost:1883` |
| `MQTT_CLIENT_ID` | não | Client ID base do backend |
| `MQTT_TOPIC` / `MQTT_ALERT_TOPIC` | não | Tópicos de telemetria e alertas |
| `MQTT_USER` / `MQTT_PASS` | não | Credenciais do broker |
| `MQTT_QOS` | não | QoS padrão (0, 1 ou 2) |
| `MQTT_AUTO_STARTUP` | não | Liga/desliga o consumidor MQTT (padrão `true`) |

> Em `prod`, a aplicação falha ao subir se `SECURITY_JWT_SECRET` ou `MONSAI_DEVICE_API_KEY`
> não estiverem definidos. É intencional: prefira falhar cedo a rodar com segredo padrão.

---

## Segurança

- **Usuários:** login em `POST /auth/login` retorna JWT; rotas de leitura/gestão exigem
  `Authorization: Bearer <token>`.
- **Dispositivos:** `POST /api/telemetria` exige `X-Device-Api-Key` (comparação em tempo constante).
- **Senhas:** BCrypt via `PasswordEncoder`.
- **Usuários inativos:** são bloqueados na autenticação.
- **Multi-tenant:** operações de idosos, usuários e asilos validam o asilo do usuário logado.
- **CORS:** centralizado em `SecurityConfig` e parametrizado por ambiente.
- **Erros:** respostas seguem `application/problem+json` sem expor stack trace ou detalhes do banco.
- **Container:** roda com usuário não-root.

### Perfis de acesso

`SUPER_ADMIN`, `GESTOR`, `CUIDADOR`, `FAMILIAR` e `ENFERMEIRO`, aplicados com
`@PreAuthorize` em cada endpoint.

---

## Endpoints principais

| Método | Rota | Acesso |
| --- | --- | --- |
| `POST` | `/auth/login` | Público |
| `POST` | `/asilos` | `SUPER_ADMIN` |
| `GET` | `/asilos` | `SUPER_ADMIN` |
| `PUT` | `/asilos/{id}` | `SUPER_ADMIN` |
| `DELETE` | `/asilos/{id}` | `SUPER_ADMIN` |
| `POST` | `/idosos` | `SUPER_ADMIN`, `GESTOR` |
| `GET` | `/idosos` | Perfis operacionais |
| `GET` | `/idosos/buscarPorSerial?serial=...` | Perfis operacionais |
| `PUT` | `/idosos/{id}` | `SUPER_ADMIN`, `GESTOR`, `FAMILIAR` |
| `DELETE` | `/idosos/{id}` | `SUPER_ADMIN`, `GESTOR` |
| `POST` | `/usuarios` | `SUPER_ADMIN`, `GESTOR` |
| `GET` | `/usuarios` | `SUPER_ADMIN`, `GESTOR` |
| `PATCH` | `/usuarios/{id}/senha` | Usuário autenticado |
| `POST` | `/usuarios/{idUsuario}/idosos/{idIdoso}` | `SUPER_ADMIN`, `GESTOR` |
| `POST` | `/api/telemetria` | Device API Key |
| `GET` | `/api/telemetria/ultima` | JWT |
| `GET` | `/api/telemetria/alertas-recentes` | JWT |
| `PATCH` | `/api/telemetria/alertas/{id}/visto` | JWT |
| `POST` | `/api/telemetria/comando-led` | JWT |
| `POST` | `/api/mqtt/simular-sensor` | JWT |

A documentação interativa completa fica em `/swagger-ui.html`.

### Exemplos rápidos

Login:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@monsai.local","senha":"admin123"}'
```

Ingestão de telemetria (simulando uma pulseira):

```bash
curl -X POST http://localhost:8080/api/telemetria \
  -H "Content-Type: application/json" \
  -H "X-Device-Api-Key: dev-device-key" \
  -d '{
    "idoso_id": 1,
    "pulseira_id": "MON-313",
    "data_hora": "2026-03-10T11:00:00",
    "sinal_vital": {
      "sinal_vital_id": "SV-001",
      "frequencia_cardiaca_bpm": 75,
      "temperatura_c": 36.5,
      "movimento": {
        "aceleracao": {"x": 0.1, "y": 0.0, "z": 9.8},
        "queda_detectada": false
      }
    },
    "localizacao": {"latitude": -23.55, "longitude": -46.63, "precisao_metro": 5.0},
    "status_do_dispositivo": {
      "status_id": "ST-001",
      "ultimo_contato": "2026-03-10T10:59:00",
      "nivel_bateria": 85,
      "status_pulseira": "ATIVO"
    }
  }'
```

Consultar alertas:

```bash
curl http://localhost:8080/api/telemetria/alertas-recentes \
  -H "Authorization: Bearer <token>"
```

---

## Integração com o frontend

Este backend alimenta o frontend React em
[allanlealluz/aaci-monsai-frontend](https://github.com/allanlealluz/aaci-monsai-frontend)
(deploy original em `aaci-monsai-frontend.firebaseapp.com`).

- No frontend, a base da API fica em `src/utils/api.js`. Em desenvolvimento, aponte para
  `http://localhost:8080`; a URL do Render só é necessária se o backend estiver publicado lá.
- Inclua a origem do frontend em `MONSAI_CORS_ALLOWED_ORIGINS`
  (ex.: `http://localhost:3000,https://aaci-monsai-frontend.firebaseapp.com`).
- O contrato de resposta de usuários mantém `asilo.id`/`asilo.nome` aninhados, como o frontend espera.
- A tela de histórico de alertas tenta abrir um WebSocket em `/ws`; como o backend não expõe
  WebSocket, ela continua funcionando pelo polling de `/api/telemetria/alertas-recentes`.

---

## Estrutura do projeto

```text
src/main/java/com/senai/monsai
├── application
│   ├── dto                 # contratos de entrada e resposta
│   └── service             # regras de negócio e transações
├── domain
│   ├── entity              # entidades JPA
│   ├── enums
│   ├── exception
│   └── repository
├── infrastructure
│   ├── config              # MQTT, Swagger, bootstrap e properties tipadas
│   └── security            # JWT, filtro de dispositivo e SecurityConfig
└── ui_interface
    ├── controller          # endpoints REST
    └── exception           # GlobalExceptionHandler (ProblemDetail)

src/main/resources
├── application.yml         # configuração base
├── application-dev.yml
├── application-prod.yml
└── db/migration            # Flyway (V1__initial_schema.sql)
```

---

## Deploy

- **Docker:** `Dockerfile` multi-stage (build com Maven, runtime com JRE 21) e usuário non-root.
- **Docker Compose:** sobe API, PostgreSQL e Mosquitto com healthcheck no banco.
- **Render:** `render.yaml` provisiona o serviço Docker e o PostgreSQL gerenciado. O Render gera
  automaticamente `SECURITY_JWT_SECRET` e `MONSAI_DEVICE_API_KEY`; CORS e MQTT são configurados
  no dashboard.

---

## Roadmap

- [ ] Refresh token e rotação de chaves JWT
- [ ] Rate limiting na ingestão de telemetria
- [ ] Métricas de domínio no Actuator/Micrometer
- [ ] Notificações (push/e-mail) para alertas críticos
- [ ] Testes de contrato da API (OpenAPI)
- [ ] Observabilidade distribuída (OpenTelemetry)

---

## Autor

Projeto acadêmico desenvolvido no **SENAI Anchieta** e mantido como peça de portfólio.

Versão congelada do trabalho original: tag `v0.1-alpha` / branch `alpha`.
