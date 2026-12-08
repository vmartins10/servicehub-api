package com.servicehub.service;

import com.servicehub.model.Review;
import com.servicehub.model.ServiceOffering;
import com.servicehub.model.ServiceRequest;
import com.servicehub.model.User;
import com.servicehub.model.dto.Responses.ReviewResponse;
import com.servicehub.model.dto.Responses.ServiceRequestResponse;
import com.servicehub.model.dto.Responses.ServiceResponse;
import com.servicehub.model.dto.Responses.UserResponse;

/** Conversão entidade → DTO de resposta (nunca expor entidade nem senha). */
final class Mappers {

    private Mappers() {
    }

    static UserResponse toUser(User user) {
        return new UserResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                user.getPhone(), user.getBio(), user.getAvatarUrl(), user.isActive(),
                user.getCreatedAt(), user.getUpdatedAt());
    }

    static ServiceResponse toService(ServiceOffering service) {
        return new ServiceResponse(
                service.getId(), service.getTitle(), service.getDescription(),
                service.getPrice(), service.getCategory(), service.isActive(),
                service.getProvider().getId(), service.getProvider().getFullName(),
                service.getCreatedAt(), service.getUpdatedAt());
    }

    static ServiceRequestResponse toRequest(ServiceRequest request) {
        return new ServiceRequestResponse(
                request.getId(),
                request.getService().getId(),
                request.getService().getTitle(),
                request.getClient().getId(),
                request.getClient().getFullName(),
                request.getService().getProvider().getId(),
                request.getStatus(),
                request.getTotalPrice(),
                request.getScheduledAt(),
                request.getNotes(),
                request.getCreatedAt(),
                request.getUpdatedAt());
    }

    static ReviewResponse toReview(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getRequest().getId(),
                review.getRequest().getService().getId(),
                review.getReviewer().getId(),
                review.getReviewer().getFullName(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt());
    }
}
