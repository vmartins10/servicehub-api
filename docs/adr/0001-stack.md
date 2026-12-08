# ADR-0001 — Stack: Java 21 + Spring Boot 4.1.1

## Problema

Escolher a stack da API do zero, compatível com o Mapa de Construção,
com o Docker Compose da entrega e com o que a turma já usa em aula
(Maven, PostgreSQL, JWT).

## Decisão

- **Java 21 LTS** com **Spring Boot 4.1.1** (parent Maven).
- **Spring Data JPA + Flyway** para o banco; `ddl-auto=validate`, de modo
  que o schema seja responsabilidade exclusiva das migrações.
- **Spring Security + JWT HS256** (Nimbus, via `oauth2-resource-server`),
  sem sessão.
- **PostgreSQL 16** (imagem `postgres:16-alpine`), o mesmo do schema-alvo.
- **springdoc-openapi 3.0.3** para o Swagger em `/docs`.
- **Lombok** só para getters/setters/construtores; DTOs como `record`.

## Consequência

- Positiva: o Boot 4 já traz as versões compatíveis de JPA, Security e
  Flyway; o Compose e o CI usam a mesma base do material de aula.
- Negativa: no Boot 4, `TestRestTemplate` mudou de módulo
  (`spring-boot-resttestclient`) e `@MockBean` virou `@MockitoBean`;
  os testes precisam seguir essas APIs novas.
- O Dockerfile precisa do Maven 3.9 + Temurin 21 no estágio de build.
