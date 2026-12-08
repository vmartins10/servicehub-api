package com.servicehub.security;

import com.servicehub.model.Role;

/** Usuário autenticado pelo JWT (claims sub, uid e roles). Vai no SecurityContext. */
public record AuthenticatedUser(Long id, String email, Role role) {
}
