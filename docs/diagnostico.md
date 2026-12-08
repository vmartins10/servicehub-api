# Diagnóstico — ServiceHub API (etapa 1 do roteiro de refatoração)

Data: 2026-12-07. Projeto construído do zero a partir do Mapa de Construção
v1.2, seguindo o schema final (`servicehub_schema.sql`) e o contrato da
seção 6. Não havia código anterior: este documento registra o que foi
implementado de primeira e o que ainda precisa de prova.

## O que já atende ao Mapa

- **Banco (§3):** migração Flyway `V1__schema_inicial.sql` com as 4 tabelas,
  CHECKs, UNIQUEs e FKs `ON DELETE RESTRICT`, exatamente como o schema-alvo.
  `ddl-auto=validate`.
- **Contrato (§5 e §6):** todas as rotas da seção 6 implementadas
  (`/api/v1`): auth, users, services, service-requests, reviews e info.
  Paginação `{content, page:{size, number, totalElements, totalPages}}`,
  máximo 100 por página; `Location` nas criações (201); 204 nas exclusões;
  `X-Request-Id` em toda resposta; CORS liberado para
  `http://localhost:5173` (métodos e headers do Mapa).
- **Erros (§5):** todo erro em ProblemDetail (RFC 9457), com
  `type = urn:servicehub:problem:<sufixo>`, `title`, `status`, `detail`,
  `instance` e `timestamp`; validação com lista `errors[]`.
- **Validação (§8):** Bean Validation nos DTOs, mensagens em português
  (senha com maiúscula e número, e-mail normalizado, preço > 0, nota 1–5,
  data futura etc.); escape de HTML nos campos de texto livre.
- **Regras (§9, RN01–RN13):** e-mail único, BCrypt, papel só CLIENT/PROVIDER
  no cadastro, prestador sempre do token, dono/ADMIN, totalPrice congelado,
  máquina de estados, avaliação só do cliente após COMPLETED e uma única vez,
  exclusão lógica com bloqueio por ordens ativas, serviço inativo some do
  catálogo e dá 404 ao público, usuário inativo não loga e o token perde a
  validade.
- **Segurança (§10):** Spring Security stateless, JWT HS256 24 h com claims
  sub/uid/roles, segredo por variável de ambiente (mínimo 32 bytes, sem ele
  a aplicação não sobe), ADMIN inicial por variável de ambiente, BOLA
  verificada no service, DTOs sem campos que o cliente não pode definir.
- **Ambiente (§11/§12):** Dockerfile multi-stage, Compose com healthcheck e
  `depends_on: service_healthy`, volume persistente, `.env.example`
  versionado, pipeline no GitHub Actions (`mvn verify` + `docker build`).

## O que falta / precisa de prova

- [ ] Rodar `docker compose up -d --build` num computador com Docker e
      confirmar `GET http://localhost:8090/api/v1/info` → `{"status":"OK"}`.
- [ ] Rodar a bancada de 15 passos (`node serve.mjs`, `localhost:5173`)
      e confirmar 15/15, ou anotar os passos vermelhos e corrigir.
- [ ] Rodar `./mvnw verify` e conferir os testes de integração (PostgreSQL
      real via Testcontainers) e a cobertura JaCoCo.
- [ ] Ampliar a cobertura de testes: hoje há 1 teste de unidade
      (máquina de estados) e 1 de integração (ciclo completo da bancada).
      O Mapa pede ao menos 1 teste por regra RN01–RN13.
- [ ] Conferir o pipeline do GitHub Actions verde no último commit.
- [ ] Revisar o Swagger em `/docs` contra o que a API realmente faz.

## O que contraria o Mapa (nada conhecido)

Nenhuma divergência conhecida no momento da escrita. Se a bancada ou os
testes revelarem alguma, registrar aqui e corrigir com migração/teste novo —
nunca editando a migração V1 já aplicada.
