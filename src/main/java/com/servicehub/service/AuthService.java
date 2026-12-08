package com.servicehub.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.servicehub.exception.ApiException;
import com.servicehub.model.Role;
import com.servicehub.model.User;
import com.servicehub.model.dto.Requests.LoginRequest;
import com.servicehub.model.dto.Requests.RegisterRequest;
import com.servicehub.model.dto.Responses.AuthResponse;
import com.servicehub.model.dto.Responses.UserResponse;
import com.servicehub.repository.UserRepository;
import com.servicehub.security.AuthenticatedUser;
import com.servicehub.security.CurrentUser;
import com.servicehub.security.TokenService;

/**
 * Cadastro e login (Mapa §6.1).
 * RN01: e-mail único (sem diferenciar maiúsculas — normalizado para minúsculas).
 * RN02: senha só como hash BCrypt, nunca em resposta.
 * RN03: no cadastro o papel só pode ser CLIENT ou PROVIDER.
 */
@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
            TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw ApiException.badRequest("O papel deve ser CLIENT ou PROVIDER.");
        }
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("email-already-exists", "E-mail já cadastrado",
                    "Já existe um usuário com este e-mail.");
        }
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(true);
        return Mappers.toUser(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("E-mail ou senha inválidos.");
        }
        if (!user.isActive()) {
            throw ApiException.unauthorized("Conta desativada.");
        }
        return AuthResponse.bearer(tokenService.generate(user), tokenService.expirationSeconds());
    }

    public UserResponse me() {
        AuthenticatedUser current = CurrentUser.require();
        User user = userRepository.findById(current.id())
                .orElseThrow(() -> ApiException.unauthorized("Usuário não encontrado."));
        return Mappers.toUser(user);
    }
}
