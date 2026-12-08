package com.servicehub.security;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.servicehub.model.Role;
import com.servicehub.model.User;

import jakarta.annotation.PostConstruct;

/**
 * Emissão e validação do JWT (Mapa §10): HS256, 24 h, claims sub (e-mail),
 * uid (id), roles, iat e exp. O segredo vem de JWT_SECRET e precisa ter
 * ao menos 32 bytes — sem ele, a aplicação não sobe.
 */
@Service
public class TokenService {

    private final byte[] secret;
    private final long expirationSeconds;

    public TokenService(
            @Value("${servicehub.jwt.secret:}") String secret,
            @Value("${servicehub.jwt.expiration-seconds:86400}") long expirationSeconds) {
        this.secret = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = expirationSeconds;
    }

    @PostConstruct
    void validateSecret() {
        if (secret.length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET precisa ter ao menos 32 caracteres. Defina a variável de ambiente JWT_SECRET.");
        }
    }

    public String generate(User user) {
        try {
            Date now = new Date();
            Date exp = new Date(now.getTime() + expirationSeconds * 1000L);
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(user.getEmail())
                    .claim("uid", user.getId())
                    .claim("roles", List.of(user.getRole().name()))
                    .issueTime(now)
                    .expirationTime(exp)
                    .jwtID(UUID.randomUUID().toString())
                    .build();
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(new MACSigner(secret));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Não foi possível assinar o token.", e);
        }
    }

    public long expirationSeconds() {
        return expirationSeconds;
    }

    /** Valida assinatura e expiração e devolve o usuário do token. */
    public AuthenticatedUser parse(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!jwt.verify(new MACVerifier(secret))) {
                throw new IllegalArgumentException("Assinatura do token inválida.");
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date exp = claims.getExpirationTime();
            if (exp == null || exp.before(new Date())) {
                throw new IllegalArgumentException("Token expirado.");
            }
            Object uid = claims.getClaim("uid");
            Long id = uid instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(uid));
            String email = claims.getSubject();
            @SuppressWarnings("unchecked")
            List<String> roles = (List<String>) claims.getClaim("roles");
            Role role = (roles == null || roles.isEmpty()) ? Role.CLIENT : Role.valueOf(roles.get(0));
            return new AuthenticatedUser(id, email, role);
        } catch (ParseException | JOSEException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Token inválido ou expirado.", e);
        }
    }
}
