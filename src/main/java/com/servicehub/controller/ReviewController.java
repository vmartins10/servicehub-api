package com.servicehub.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.servicehub.model.dto.Responses.ReviewResponse;
import com.servicehub.service.ReviewService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Avaliações (Mapa §6.5). */
@RestController
@RequestMapping("/api/v1/reviews")
@Tag(name = "Avaliações", description = "Leitura pública de avaliações")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver avaliação", description = "Público.")
    public ResponseEntity<ReviewResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(service.get(id));
    }
}
