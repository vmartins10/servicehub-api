package com.servicehub.controller;

import java.math.BigDecimal;
import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.servicehub.model.dto.Requests.ServiceCreateRequest;
import com.servicehub.model.dto.Requests.ServiceUpdateRequest;
import com.servicehub.model.dto.Responses.PageResponse;
import com.servicehub.model.dto.Responses.ReviewResponse;
import com.servicehub.model.dto.Responses.ServiceResponse;
import com.servicehub.service.ServiceOfferingService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Serviços (Mapa §6.3). */
@RestController
@RequestMapping("/api/v1/services")
@Tag(name = "Serviços", description = "Catálogo de serviços")
public class ServiceController {

    private final ServiceOfferingService service;

    public ServiceController(ServiceOfferingService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar serviços", description = "Público, só ativos. Filtros: category, providerId, minPrice, maxPrice, q (título).")
    public ResponseEntity<PageResponse<ServiceResponse>> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long providerId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(service.search(category, providerId, minPrice, maxPrice, q, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver serviço", description = "Público. Serviço inativo: 404 para o público, visível ao dono e ao ADMIN.")
    public ResponseEntity<ServiceResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(service.get(id));
    }

    @PostMapping
    @Operation(summary = "Publicar serviço", description = "Somente PROVIDER. O prestador é o usuário do token.")
    public ResponseEntity<ServiceResponse> create(@Valid @RequestBody ServiceCreateRequest request) {
        ServiceResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/services/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar serviço", description = "Dono ou ADMIN. active=false com ordens ativas: 409.")
    public ResponseEntity<ServiceResponse> update(@PathVariable Long id,
            @Valid @RequestBody ServiceUpdateRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir serviço", description = "Dono ou ADMIN. Exclusão lógica; 409 com ordens ativas.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "Avaliações do serviço", description = "Público. Página de avaliações.")
    public ResponseEntity<PageResponse<ReviewResponse>> listReviews(@PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(service.listReviews(id, pageable));
    }
}
