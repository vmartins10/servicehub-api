package com.servicehub.security;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.servicehub.model.User;
import com.servicehub.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lê o Bearer token, valida com o TokenService e confere o usuário no
 * banco a cada requisição (RN11: usuário inativo → 401, token deixa de valer).
 * Sem token, segue sem autenticação — a cadeia de segurança decide (401).
 */
@Component
@Order(2)
public class JwtAuthFilter extends OncePerRequestFilter {

    private final TokenService tokenService;
    private final UserRepository userRepository;

    public JwtAuthFilter(TokenService tokenService, UserRepository userRepository) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring("Bearer ".length()).trim();
            try {
                AuthenticatedUser auth = tokenService.parse(token);
                User user = userRepository.findById(auth.id()).orElse(null);
                if (user == null || !user.isActive()) {
                    writeUnauthorized(request, response, "Token inválido ou conta desativada.");
                    return;
                }
                // O papel vem do banco (mudança de papel vale imediatamente).
                AuthenticatedUser current = new AuthenticatedUser(user.getId(), user.getEmail(), user.getRole());
                var authentication = new UsernamePasswordAuthenticationToken(
                        current, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (IllegalArgumentException e) {
                writeUnauthorized(request, response, "Token inválido ou expirado.");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private static void writeUnauthorized(HttpServletRequest request, HttpServletResponse response,
            String detail) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/problem+json");
        String body = """
                {"type":"urn:servicehub:problem:unauthorized","title":"Não autenticado","status":401,"detail":"%s","instance":"%s","timestamp":"%s"}"""
                .formatted(escape(detail), request.getRequestURI(), Instant.now().toString());
        response.getWriter().write(body);
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
