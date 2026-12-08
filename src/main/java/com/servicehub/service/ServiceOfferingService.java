package com.servicehub.service;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.servicehub.config.TextSanitizer;
import com.servicehub.exception.ApiException;
import com.servicehub.model.Role;
import com.servicehub.model.ServiceCategory;
import com.servicehub.model.ServiceOffering;
import com.servicehub.model.User;
import com.servicehub.model.dto.Requests.ServiceCreateRequest;
import com.servicehub.model.dto.Requests.ServiceUpdateRequest;
import com.servicehub.model.dto.Responses.PageResponse;
import com.servicehub.model.dto.Responses.ReviewResponse;
import com.servicehub.model.dto.Responses.ServiceResponse;
import com.servicehub.repository.ReviewRepository;
import com.servicehub.repository.ServiceOfferingRepository;
import com.servicehub.repository.ServiceRequestRepository;
import com.servicehub.repository.UserRepository;
import com.servicehub.security.AuthenticatedUser;
import com.servicehub.security.CurrentUser;

/**
 * Serviços (Mapa §6.3).
 * RN04: o prestador é sempre o usuário autenticado que criou o serviço.
 * RN05: só o dono ou um ADMIN altera ou desativa um serviço.
 * RN12: serviço inativo não aparece nas listagens e responde 404 ao público.
 */
@Service
@Transactional(readOnly = true)
public class ServiceOfferingService {

    private final ServiceOfferingRepository serviceRepository;
    private final ServiceRequestRepository requestRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    public ServiceOfferingService(ServiceOfferingRepository serviceRepository,
            ServiceRequestRepository requestRepository, ReviewRepository reviewRepository,
            UserRepository userRepository) {
        this.serviceRepository = serviceRepository;
        this.requestRepository = requestRepository;
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
    }

    public PageResponse<ServiceResponse> search(String category, Long providerId,
            BigDecimal minPrice, BigDecimal maxPrice, String q, Pageable pageable) {
        ServiceCategory parsed = parseCategory(category);
        Page<ServiceOffering> page = serviceRepository.searchActive(
                parsed, providerId, minPrice, maxPrice, blankToNull(q), pageable);
        return toPage(page);
    }

    public ServiceResponse get(Long id) {
        return Mappers.toService(loadVisible(id));
    }

    @Transactional
    public ServiceResponse create(ServiceCreateRequest request) {
        AuthenticatedUser current = CurrentUser.require();
        if (current.role() != Role.PROVIDER) {
            throw ApiException.forbidden("Somente prestadores podem publicar serviços.");
        }
        User provider = userRepository.findById(current.id())
                .orElseThrow(() -> ApiException.unauthorized("Usuário não encontrado."));
        ServiceOffering service = new ServiceOffering();
        service.setTitle(request.title().trim());
        service.setDescription(TextSanitizer.escape(request.description()));
        service.setPrice(request.price());
        service.setCategory(request.category());
        service.setProvider(provider);
        service.setActive(true);
        return Mappers.toService(serviceRepository.save(service));
    }

    @Transactional
    public ServiceResponse update(Long id, ServiceUpdateRequest request) {
        ServiceOffering service = loadVisible(id);
        requireOwnerOrAdmin(service);
        if (request.title() != null) {
            service.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            service.setDescription(TextSanitizer.escape(request.description()));
        }
        if (request.price() != null) {
            service.setPrice(request.price());
        }
        if (request.category() != null) {
            service.setCategory(request.category());
        }
        if (request.active() != null && !request.active() && service.isActive()) {
            checkNoActiveOrders(service);
            service.setActive(false);
        } else if (request.active() != null) {
            service.setActive(request.active());
        }
        return Mappers.toService(serviceRepository.save(service));
    }

    @Transactional
    public void delete(Long id) {
        ServiceOffering service = loadVisible(id);
        requireOwnerOrAdmin(service);
        checkNoActiveOrders(service);
        service.setActive(false);
        serviceRepository.save(service);
    }

    public PageResponse<ReviewResponse> listReviews(Long serviceId, Pageable pageable) {
        loadVisible(serviceId);
        Page<ReviewResponse> page = reviewRepository.findByServiceId(serviceId, pageable)
                .map(Mappers::toReview);
        return new PageResponse<>(page.getContent(),
                new PageResponse.PageInfo(page.getSize(), page.getNumber(),
                        page.getTotalElements(), page.getTotalPages()));
    }

    /** Serviço visível para quem chama: inativo só para o dono e o ADMIN (RN12). */
    ServiceOffering loadVisible(Long id) {
        ServiceOffering service = serviceRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Serviço não encontrado."));
        if (!service.isActive()) {
            AuthenticatedUser current = CurrentUser.current();
            boolean ownerOrAdmin = current != null
                    && (current.role() == Role.ADMIN || current.id().equals(service.getProvider().getId()));
            if (!ownerOrAdmin) {
                throw ApiException.notFound("Serviço não encontrado.");
            }
        }
        return service;
    }

    private void requireOwnerOrAdmin(ServiceOffering service) {
        AuthenticatedUser current = CurrentUser.require();
        if (current.role() != Role.ADMIN && !current.id().equals(service.getProvider().getId())) {
            throw ApiException.forbidden("Somente o dono do serviço ou um ADMIN pode alterá-lo.");
        }
    }

    private void checkNoActiveOrders(ServiceOffering service) {
        if (requestRepository.countActiveByServiceId(service.getId()) > 0) {
            throw ApiException.conflict("business-rule", "Operação não permitida",
                    "Serviço com ordens ativas (PENDING, ACCEPTED ou IN_PROGRESS) não pode ser desativado.");
        }
    }

    private static ServiceCategory parseCategory(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        try {
            return ServiceCategory.valueOf(category.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest(
                    "Categoria inválida. Valores aceitos: "
                            + java.util.Arrays.stream(ServiceCategory.values())
                                    .map(Enum::name)
                                    .collect(java.util.stream.Collectors.joining(", "))
                            + ".");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static PageResponse<ServiceResponse> toPage(Page<ServiceOffering> page) {
        return new PageResponse<>(
                page.map(Mappers::toService).getContent(),
                new PageResponse.PageInfo(page.getSize(), page.getNumber(),
                        page.getTotalElements(), page.getTotalPages()));
    }
}
