package com.servicehub.model.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.servicehub.model.RequestStatus;
import com.servicehub.model.Role;
import com.servicehub.model.ServiceCategory;

/**
 * DTOs de saída (Mapa §7). Nunca expõem senha, hash ou campo interno
 * do Hibernate. Datas em ISO-8601 sem fuso, como no Mapa.
 */
public final class Responses {

    private Responses() {
    }

    public record AuthResponse(String accessToken, String tokenType, long expiresIn) {
        public static AuthResponse bearer(String token, long expiresIn) {
            return new AuthResponse(token, "Bearer", expiresIn);
        }
    }

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            Role role,
            String phone,
            String bio,
            String avatarUrl,
            boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record ServiceResponse(
            Long id,
            String title,
            String description,
            BigDecimal price,
            ServiceCategory category,
            boolean active,
            Long providerId,
            String providerName,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record ServiceRequestResponse(
            Long id,
            Long serviceId,
            String serviceTitle,
            Long clientId,
            String clientName,
            Long providerId,
            RequestStatus status,
            BigDecimal totalPrice,
            LocalDateTime scheduledAt,
            String notes,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record ReviewResponse(
            Long id,
            Long requestId,
            Long serviceId,
            Long reviewerId,
            String reviewerName,
            Short rating,
            String comment,
            LocalDateTime createdAt) {
    }

    /** Página no formato do Mapa §5: {content, page:{size, number, totalElements, totalPages}}. */
    public record PageResponse<T>(List<T> content, PageInfo page) {
        public record PageInfo(int size, int number, long totalElements, int totalPages) {
        }
    }
}
