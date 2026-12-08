package com.servicehub.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.servicehub.config.TextSanitizer;
import com.servicehub.exception.ApiException;
import com.servicehub.model.Role;
import com.servicehub.model.User;
import com.servicehub.model.dto.Requests.ActiveChangeRequest;
import com.servicehub.model.dto.Requests.RoleChangeRequest;
import com.servicehub.model.dto.Requests.UserUpdateRequest;
import com.servicehub.model.dto.Responses.PageResponse;
import com.servicehub.model.dto.Responses.UserResponse;
import com.servicehub.repository.ServiceOfferingRepository;
import com.servicehub.repository.ServiceRequestRepository;
import com.servicehub.repository.UserRepository;
import com.servicehub.security.AuthenticatedUser;
import com.servicehub.security.CurrentUser;

/**
 * Gestão de usuários (Mapa §6.2).
 * RN10: usuário com ordens ativas não pode ser excluído/desativado.
 * RN11: desativar um usuário desativa os serviços dele; inativo não loga.
 * RN13: uma pessoa só vê o próprio perfil (ADMIN vê tudo).
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final ServiceRequestRepository requestRepository;
    private final ServiceOfferingRepository serviceRepository;

    public UserService(UserRepository userRepository, ServiceRequestRepository requestRepository,
            ServiceOfferingRepository serviceRepository) {
        this.userRepository = userRepository;
        this.requestRepository = requestRepository;
        this.serviceRepository = serviceRepository;
    }

    public PageResponse<UserResponse> list(Pageable pageable) {
        requireAdmin();
        Page<User> page = userRepository.findAll(pageable);
        return toPage(page);
    }

    public UserResponse get(Long id) {
        AuthenticatedUser current = CurrentUser.require();
        if (!current.role().equals(Role.ADMIN) && !current.id().equals(id)) {
            throw ApiException.forbidden("Você só pode ver o seu próprio perfil.");
        }
        return Mappers.toUser(load(id));
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request) {
        AuthenticatedUser current = CurrentUser.require();
        if (!current.role().equals(Role.ADMIN) && !current.id().equals(id)) {
            throw ApiException.forbidden("Você só pode editar o seu próprio perfil.");
        }
        User user = load(id);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setBio(TextSanitizer.escape(request.bio()));
        user.setAvatarUrl(request.avatarUrl());
        return Mappers.toUser(userRepository.save(user));
    }

    @Transactional
    public void delete(Long id) {
        requireAdmin();
        AuthenticatedUser current = CurrentUser.require();
        if (current.id().equals(id)) {
            throw ApiException.conflict("business-rule", "Operação não permitida",
                    "Você não pode excluir a sua própria conta.");
        }
        User user = load(id);
        checkCanDeactivate(user);
        deactivate(user);
    }

    @Transactional
    public UserResponse changeRole(Long id, RoleChangeRequest request) {
        requireAdmin();
        AuthenticatedUser current = CurrentUser.require();
        if (current.id().equals(id)) {
            throw ApiException.conflict("business-rule", "Operação não permitida",
                    "Você não pode alterar o seu próprio papel.");
        }
        User user = load(id);
        if (user.getRole() == Role.ADMIN && request.role() != Role.ADMIN
                && userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw ApiException.conflict("business-rule", "Operação não permitida",
                    "Não é possível remover o último ADMIN.");
        }
        user.setRole(request.role());
        return Mappers.toUser(userRepository.save(user));
    }

    @Transactional
    public UserResponse changeActive(Long id, ActiveChangeRequest request) {
        requireAdmin();
        AuthenticatedUser current = CurrentUser.require();
        User user = load(id);
        if (Boolean.FALSE.equals(request.active())) {
            if (current.id().equals(id)) {
                throw ApiException.conflict("business-rule", "Operação não permitida",
                        "Você não pode desativar a sua própria conta.");
            }
            checkCanDeactivate(user);
            deactivate(user);
        } else {
            user.setActive(true);
            userRepository.save(user);
        }
        return Mappers.toUser(user);
    }

    private void checkCanDeactivate(User user) {
        if (requestRepository.countActiveByUserId(user.getId()) > 0) {
            throw ApiException.conflict("business-rule", "Operação não permitida",
                    "Usuário com ordens ativas (PENDING, ACCEPTED ou IN_PROGRESS) não pode ser desativado.");
        }
        if (user.getRole() == Role.ADMIN
                && userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw ApiException.conflict("business-rule", "Operação não permitida",
                    "Não é possível desativar o último ADMIN.");
        }
    }

    /** RN11: desativar um usuário desativa os serviços dele. */
    private void deactivate(User user) {
        user.setActive(false);
        userRepository.save(user);
        serviceRepository.findByProviderId(user.getId()).forEach(service -> {
            service.setActive(false);
            serviceRepository.save(service);
        });
    }

    User load(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Usuário não encontrado."));
    }

    private static void requireAdmin() {
        if (!CurrentUser.isAdmin()) {
            throw ApiException.forbidden("Esta operação é exclusiva do ADMIN.");
        }
    }

    private static PageResponse<UserResponse> toPage(Page<User> page) {
        return new PageResponse<>(
                page.map(Mappers::toUser).getContent(),
                new PageResponse.PageInfo(page.getSize(), page.getNumber(),
                        page.getTotalElements(), page.getTotalPages()));
    }
}
