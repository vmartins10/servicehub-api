# ADR-0002 — Exclusão lógica (soft delete)

## Problema

Apagar um prestador apagaria o histórico de ordens e avaliações de outras
pessoas. Um `DELETE` físico também deixaria registros órfãos.

## Decisão

- "Excluir" usuário ou serviço significa marcar `is_active = false`.
- Todas as FKs usam `ON DELETE RESTRICT`, coerente com a exclusão lógica:
  o banco recusa um `DELETE` físico que deixaria órfãos.
- Serviço inativo some das listagens e responde 404 ao público; dono e
  ADMIN continuam vendo (RN12).
- Usuário ou serviço com ordens PENDING, ACCEPTED ou IN_PROGRESS não pode
  ser desativado (RN10).
- Desativar um usuário desativa os serviços dele (RN11).

## Consequência

- Positiva: o histórico é preservado; a exclusão pode ser revertida com
  `PATCH /users/{id}/active` (`active: true`).
- Negativa: toda consulta de catálogo precisa filtrar `is_active = true`;
  esquecer o filtro expõe dados excluídos — os testes de listagem cobrem isso.
