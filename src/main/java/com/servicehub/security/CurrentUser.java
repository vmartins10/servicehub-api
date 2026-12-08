package com.servicehub.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.servicehub.exception.ApiException;
import com.servicehub.model.Role;

/** Acesso ao usuário autenticado a partir do SecurityContext. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static AuthenticatedUser current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser user)) {
            return null;
        }
        return user;
    }

    public static AuthenticatedUser require() {
        AuthenticatedUser user = current();
        if (user == null) {
            throw ApiException.unauthorized("É necessário um token de acesso válido.");
        }
        return user;
    }

    public static boolean isAdmin() {
        AuthenticatedUser user = current();
        return user != null && user.role() == Role.ADMIN;
    }

    public static boolean isSelf(Long userId) {
        AuthenticatedUser user = current();
        return user != null && user.id().equals(userId);
    }
}
