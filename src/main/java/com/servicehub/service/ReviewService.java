package com.servicehub.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.servicehub.exception.ApiException;
import com.servicehub.model.dto.Responses.ReviewResponse;
import com.servicehub.repository.ReviewRepository;

/** Leitura pública de uma avaliação (Mapa §6.5). */
@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;

    public ReviewService(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    public ReviewResponse get(Long id) {
        return reviewRepository.findById(id)
                .map(Mappers::toReview)
                .orElseThrow(() -> ApiException.notFound("Avaliação não encontrada."));
    }
}
