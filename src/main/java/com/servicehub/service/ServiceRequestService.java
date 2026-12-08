package com.servicehub.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.servicehub.config.TextSanitizer;
import com.servicehub.exception.ApiException;
import com.servicehub.model.RequestStatus;
import com.servicehub.model.Role;
import com.servicehub.model.ServiceOffering;
import com.servicehub.model.ServiceRequest;
import com.servicehub.model.User;
import com.servicehub.model.dto.Requests.ReviewCreateRequest;
import com.servicehub.model.dto.Requests.ServiceRequestCreateRequest;
import com.servicehub.model.dto.Requests.StatusChangeRequest;
import com.servicehub.model.dto.Responses.PageResponse;
import com.servicehub.model.dto.Responses.ReviewResponse;
import com.servicehub.model.dto.Responses.ServiceRequestResponse;
import com.servicehub.repository.ReviewRepository;
import com.servicehub.repository.ServiceOfferingRepository;
import com.servicehub.repository.ServiceRequestRepository;
import com.servicehub.repository.UserRepository;
import com.servicehub.security.AuthenticatedUser;
import com.servicehub.security.CurrentUser;

/**
 * Ordens de serviço e avaliações (Mapa §6.4 e §4).
 * RN06: CLIENT e PROVIDER podem abrir ordens; ninguém contrata o próprio
 * serviço; o serviço precisa estar ativo. RN07: totalPrice é o preço do
 * serviço no momento da criação. RN08: transições seguem a tabela da
 * seção 4. RN09: só quem abriu a ordem avalia, só depois de COMPLETED,
 * uma única vez.
 */
@Service
@Transactional(readOnly = true)
public class ServiceRequestService {

    private final ServiceRequestRepository requestRepository;
    private final ServiceOfferingRepository serviceRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    public ServiceRequestService(ServiceRequestRepository requestRepository,
            ServiceOfferingRepository serviceRepository, ReviewRepository reviewRepository,
            UserRepository userRepository) {
        this.requestRepository = requestRepository;
        this.serviceRepository = serviceRepository;
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ServiceRequestResponse create(ServiceRequestCreateRequest request) {
        AuthenticatedUser current = CurrentUser.require();
        if (current.role() == Role.ADMIN) {
            throw ApiException.forbidden("O ADMIN não pode abrir ordens de serviço.");
        }
        ServiceOffering service = serviceRepository.findById(request.serviceId())
                .orElseThrow(() -> ApiException.notFound("Serviço não encontrado."));
        if (!service.isActive()) {
            throw ApiException.conflict("business-rule", "Serviço indisponível",
                    "Não é possível contratar um serviço inativo.");
        }
        if (service.getProvider().getId().equals(current.id())) {
            throw ApiException.conflict("business-rule", "Operação não permitida",
                    "Você não pode contratar o seu próprio serviço.");
        }
        User client = userRepository.findById(current.id())
                .orElseThrow(() -> ApiException.unauthorized("Usuário não encontrado."));
        ServiceRequest order = new ServiceRequest();
        order.setService(service);
        order.setClient(client);
        order.setStatus(RequestStatus.PENDING);
        order.setScheduledAt(request.scheduledAt());
        order.setNotes(TextSanitizer.escape(request.notes()));
        order.setTotalPrice(service.getPrice());
        return Mappers.toRequest(requestRepository.save(order));
    }

    public PageResponse<ServiceRequestResponse> list(RequestStatus status, String role,
            Pageable pageable) {
        AuthenticatedUser current = CurrentUser.require();
        if (role != null && !role.isBlank()
                && !role.equalsIgnoreCase("client") && !role.equalsIgnoreCase("provider")) {
            throw ApiException.badRequest("O filtro role deve ser client ou provider.");
        }
        Page<ServiceRequest> page = requestRepository.listForUser(
                current.id(), current.role() == Role.ADMIN, status,
                role == null ? null : role.toLowerCase(), pageable);
        return new PageResponse<>(
                page.map(Mappers::toRequest).getContent(),
                new PageResponse.PageInfo(page.getSize(), page.getNumber(),
                        page.getTotalElements(), page.getTotalPages()));
    }

    public ServiceRequestResponse get(Long id) {
        return Mappers.toRequest(loadVisible(id));
    }

    @Transactional
    public ServiceRequestResponse changeStatus(Long id, StatusChangeRequest request) {
        AuthenticatedUser current = CurrentUser.require();
        ServiceRequest order = requestRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Ordem de serviço não encontrada."));
        Long providerId = order.getService().getProvider().getId();
        boolean isAdmin = current.role() == Role.ADMIN;
        boolean isProvider = current.id().equals(providerId);
        boolean isClient = current.id().equals(order.getClient().getId());

        // §4: quem não tem relação com a ordem recebe 403 antes da transição ser avaliada.
        if (!isAdmin && !isProvider && !isClient) {
            throw ApiException.forbidden("Você não participa desta ordem de serviço.");
        }

        RequestStatus target = request.status();
        // Quem pode pedir cada transição (tabela da seção 4). O prestador pode
        // tentar qualquer alvo — a validade é decidida pela máquina de estados
        // (409). O cliente só pode pedir CANCELLED; outro alvo dele é 403.
        // Quem não tem relação com a ordem já recebeu 403 acima.
        boolean allowed = isAdmin || isProvider || (isClient && target == RequestStatus.CANCELLED);
        if (!allowed) {
            throw ApiException.forbidden("Você não pode mudar esta ordem para " + target + ".");
        }
        if (!order.getStatus().canTransitionTo(target)) {
            throw ApiException.conflict("invalid-transition", "Transição de status inválida",
                    "Não é possível mudar de " + order.getStatus() + " para " + target + ".");
        }
        order.setStatus(target);
        return Mappers.toRequest(requestRepository.save(order));
    }

    @Transactional
    public ReviewResponse createReview(Long requestId, ReviewCreateRequest request) {
        AuthenticatedUser current = CurrentUser.require();
        ServiceRequest order = requestRepository.findById(requestId)
                .orElseThrow(() -> ApiException.notFound("Ordem de serviço não encontrada."));
        if (!current.id().equals(order.getClient().getId())) {
            throw ApiException.forbidden("Somente quem abriu a ordem pode avaliá-la.");
        }
        if (order.getStatus() != RequestStatus.COMPLETED) {
            throw ApiException.conflict("business-rule", "Ordem ainda não concluída",
                    "Só é possível avaliar uma ordem concluída.");
        }
        if (reviewRepository.existsByRequestId(requestId)) {
            throw ApiException.conflict("business-rule", "Ordem já avaliada",
                    "Esta ordem já foi avaliada.");
        }
        User reviewer = userRepository.findById(current.id())
                .orElseThrow(() -> ApiException.unauthorized("Usuário não encontrado."));
        var review = new com.servicehub.model.Review();
        review.setRequest(order);
        review.setReviewer(reviewer);
        review.setRating(request.rating());
        review.setComment(TextSanitizer.escape(request.comment()));
        return Mappers.toReview(reviewRepository.save(review));
    }

    /** Ordem visível para quem chama: cliente, prestador do serviço ou ADMIN (RN13). */
    private ServiceRequest loadVisible(Long id) {
        AuthenticatedUser current = CurrentUser.require();
        ServiceRequest order = requestRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Ordem de serviço não encontrada."));
        boolean participant = current.role() == Role.ADMIN
                || current.id().equals(order.getClient().getId())
                || current.id().equals(order.getService().getProvider().getId());
        if (!participant) {
            throw ApiException.forbidden("Você não participa desta ordem de serviço.");
        }
        return order;
    }
}
