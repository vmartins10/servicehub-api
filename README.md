# ServiceHub API

API REST de gestão de prestadores de serviço, serviços, ordens de serviço e avaliações.
Projeto PBL da disciplina **Desenvolvimento de API Back-End** (Engenharia de Software,
6º período, UniEVANGÉLICA).

Stack: Java 21, Spring Boot 4.1.1, Spring Data JPA, Spring Security (JWT HS256),
Flyway, PostgreSQL 16, OpenAPI (Swagger em `/docs`).

## Pré-requisitos

- JDK 21
- Docker Desktop (rodando)
- Git

## Rodar com Docker (recomendado)

```bash
docker compose up -d --build
```

- API em `http://localhost:8090` (Swagger em `/docs`), PostgreSQL 16 em `localhost:5433`.
- A API só sobe depois que o Postgres passa no healthcheck.
- Dados persistem no volume `pg_data` (`docker compose down` mantém; `down -v` apaga).
- Variáveis: copie `.env.example` para `.env` (opcional) e troque `JWT_SECRET`,
  senha do admin, portas (`API_PORT`, `DB_PORT`) etc.
- Admin inicial padrão do Compose: `admin@servicehub.com` / `Admin123`.

## Como rodar localmente (sem Docker, só o banco)

```bash
docker compose up -d postgres        # Postgres em localhost:5433
# a API não sobe sem JWT_SECRET (mínimo 32 caracteres)
export JWT_SECRET=troque-este-segredo-por-um-com-ao-menos-32-caracteres
export SERVICEHUB_ADMIN_EMAIL=admin@servicehub.com SERVICEHUB_ADMIN_PASSWORD=Admin123
./mvnw spring-boot:run               # Windows: mvnw.cmd spring-boot:run
```

A API sobe em `http://localhost:8080`.

### Variáveis de ambiente

| Variável | Padrão | Uso |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5433/servicehub` | URL JDBC do Postgres |
| `DB_USER` | `servicehub` | Usuário do banco |
| `DB_PASS` | `secret` | Senha do banco |
| `DB_NAME` | `servicehub` | Nome do banco (usado pelo Compose) |
| `SERVER_PORT` | `8080` | Porta HTTP da API |
| `JWT_SECRET` | *(obrigatório)* | Chave HS256 dos tokens, mínimo 32 bytes; sem ela a API não sobe |
| `JWT_EXPIRATION_SECONDS` | `86400` | Validade do token (24 h) |
| `SERVICEHUB_ADMIN_EMAIL` / `SERVICEHUB_ADMIN_PASSWORD` | *(vazio)* | Cria o primeiro ADMIN no startup |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Origens do navegador autorizadas (a bancada usa 5173) |

## Como testar

```bash
./mvnw verify
```

Os testes de integração sobem um PostgreSQL real em container (Testcontainers),
então **o Docker precisa estar rodando**. O relatório de cobertura (JaCoCo)
fica em `target/site/jacoco/index.html`.

## Documentação

- Swagger UI: `http://localhost:8090/docs`
- Especificação OpenAPI: `http://localhost:8090/api-docs`
- Todas as rotas começam com `/api/v1`. Listagens são paginadas
  (`?page=0&size=20&sort=createdAt,desc`, máximo 100 por página).
- O contrato completo está no **Mapa de Construção** (seções 5 a 9):
  endpoints, payloads, validações e regras RN01–RN13.

## Autenticação

1. `POST /api/v1/auth/register` com `fullName`, `email`, `password` e `role`
   (`CLIENT` ou `PROVIDER`).
2. `POST /api/v1/auth/login` devolve `accessToken` (JWT, 24 h).
3. Envie `Authorization: Bearer <accessToken>` nas rotas protegidas.
   No Swagger, use o botão **Authorize**.

Públicas: cadastro, login, leitura do catálogo de serviços, avaliações de um
serviço e `/api/v1/info`.

## Fluxo principal

| Passo | Quem | Chamada |
| --- | --- | --- |
| Publicar serviço | PROVIDER | `POST /api/v1/services` |
| Contratar (ordem PENDING) | CLIENT ou outro PROVIDER | `POST /api/v1/service-requests` |
| Aceitar, iniciar, concluir | prestador do serviço | `PATCH /api/v1/service-requests/{id}/status` |
| Cancelar (antes de iniciar) | cliente ou prestador | `PATCH /api/v1/service-requests/{id}/status` |
| Avaliar (nota 1–5) | quem contratou, após COMPLETED | `POST /api/v1/service-requests/{id}/reviews` |

## Bancada de testes (15 passos)

A bancada do professor roda o ciclo completo contra esta API. Para rodar
localmente, baixe o repositório da bancada e, com a API no ar:

```bash
cd frontend   # pasta frontend do repositório da bancada
node serve.mjs
```

Abra `http://localhost:5173`, preencha nome/equipe, link do repositório e
`http://localhost:8090`, clique em **Executar ciclo completo** e depois em
**Gerar PDF**. Envie o PDF no AVA sem editar.

## Contrato de erro

Todo erro responde `application/problem+json` no formato ProblemDetail
(RFC 9457), com `type` no formato `urn:servicehub:problem:<sufixo>`.
Toda resposta traz o header `X-Request-Id`.

## Observabilidade

- `GET /actuator/health` (público) e `GET /actuator/info`.
- `GET /actuator/metrics` e `GET /actuator/prometheus` (só ADMIN).
