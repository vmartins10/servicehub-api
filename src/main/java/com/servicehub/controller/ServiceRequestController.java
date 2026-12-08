package com.servicehub.controller;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.servicehub.model.RequestStatus;
import com.servicehub.model.dto.Requests.ReviewCreateRequest;
import com.servicehub.model.dto.Requests.ServiceRequestCreateRequest;
import com.servicehub.model.dto.Requests.StatusChangeRequest;
import com.servicehub.model.dto.Responses.PageResponse;
import com.servicehub.model.dto.Responses.ReviewResponse;
import com.servicehub.model.dto.Responses.ServiceRequestResponse;
import com.servicehub.service.ServiceRequestService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Ordens de serviço e avaliações (Mapa §6.4). */
@RestController
@RequestMapping("/api/v1/service-requests")
@Tag(name = "Ordens de serviço", description = "Contratação, ciclo de vida e avaliações")
public class ServiceRequestController {

    private final ServiceRequestService service;

    public ServiceRequestController(ServiceRequestService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Contratar serviço", description = "CLIENT ou PROVIDER. Cria a ordem em PENDING, com totalPrice copiado do serviço.")
    public ResponseEntity<ServiceRequestResponse> create(
            @Valid @RequestBody ServiceRequestCreateRequest request) {
        ServiceRequestResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/service-requests/" + created.id()))
                .body(created);
    }

    @GetMapping
    @Operation(summary = "Listar ordens", description = "Só as ordens em que o usuário é cliente ou prestador (ADMIN vê todas). Filtros: status, role=client|provider.")
    public ResponseEntity<PageResponse<ServiceRequestResponse>> list(
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) String role,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(service.list(status, role, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver ordem", description = "Cliente da ordem, prestador do serviço ou ADMIN.")
    public ResponseEntity<ServiceRequestResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(service.get(id));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Mudar status da ordem", description = "Segue a máquina de estados da seção 4. Transição inválida: 409 invalid-transition.")
    public ResponseEntity<ServiceRequestResponse> changeStatus(@PathVariable Long id,
            @Valid @RequestBody StatusChangeRequest request) {
        return ResponseEntity.ok(service.changeStatus(id, request));
    }

    @PostMapping("/{id}/reviews")
    @Operation(summary = "Avaliar ordem", description = "Somente quem abriu a ordem, só depois de COMPLETED, uma única vez.")
    public ResponseEntity<ReviewResponse> createReview(@PathVariable Long id,
            @Valid @RequestBody ReviewCreateRequest request) {
        ReviewResponse created = service.createReview(id, request);
        return ResponseEntity.created(URI.create("/api/v1/reviews/" + created.id())).body(created);
    }
}
