package com.servicehub.model.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.servicehub.model.Role;
import com.servicehub.model.ServiceCategory;
import com.servicehub.model.RequestStatus;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTOs de entrada (Mapa §7 e §8). Mensagens de validação em português.
 * Nenhum DTO de entrada tem id, role de ADMIN, providerId, clientId ou
 * status na criação: campos que o cliente não pode definir (OWASP API3).
 */
public final class Requests {

    private Requests() {
    }

    public record RegisterRequest(
            @NotBlank(message = "O nome completo é obrigatório.")
            @Size(min = 2, max = 100, message = "O nome completo deve ter de 2 a 100 caracteres.")
            String fullName,

            @NotBlank(message = "O e-mail é obrigatório.")
            @Email(message = "O e-mail deve ser válido.")
            @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres.")
            String email,

            @NotBlank(message = "A senha é obrigatória.")
            @Size(min = 8, max = 72, message = "A senha deve ter de 8 a 72 caracteres.")
            @Pattern(regexp = "^(?=.*[A-Z])(?=.*\\d).+$",
                    message = "A senha deve ter ao menos uma letra maiúscula e um número.")
            String password,

            @NotNull(message = "O papel é obrigatório.")
            Role role) {
    }

    public record LoginRequest(
            @NotBlank(message = "O e-mail é obrigatório.")
            @Email(message = "O e-mail deve ser válido.")
            String email,

            @NotBlank(message = "A senha é obrigatória.")
            String password) {
    }

    public record UserUpdateRequest(
            @NotBlank(message = "O nome completo é obrigatório.")
            @Size(min = 2, max = 100, message = "O nome completo deve ter de 2 a 100 caracteres.")
            String fullName,

            @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres.")
            String phone,

            @Size(max = 2000, message = "A biografia deve ter no máximo 2000 caracteres.")
            String bio,

            @Size(max = 500, message = "O endereço do avatar deve ter no máximo 500 caracteres.")
            String avatarUrl) {
    }

    public record RoleChangeRequest(
            @NotNull(message = "O papel é obrigatório.")
            Role role) {
    }

    public record ActiveChangeRequest(
            @NotNull(message = "O campo active é obrigatório.")
            Boolean active) {
    }

    public record ServiceCreateRequest(
            @NotBlank(message = "O título é obrigatório.")
            @Size(min = 3, max = 150, message = "O título deve ter de 3 a 150 caracteres.")
            String title,

            @Size(max = 2000, message = "A descrição deve ter no máximo 2000 caracteres.")
            String description,

            @NotNull(message = "O preço é obrigatório.")
            @DecimalMin(value = "0.01", message = "O preço deve ser maior que zero.")
            @DecimalMax(value = "99999999.99", message = "O preço deve ser no máximo 99.999.999,99.")
            BigDecimal price,

            @NotNull(message = "A categoria é obrigatória.")
            ServiceCategory category) {
    }

    /** PUT de serviço: os mesmos campos da criação, todos opcionais, mais active. */
    public record ServiceUpdateRequest(
            @Size(min = 3, max = 150, message = "O título deve ter de 3 a 150 caracteres.")
            String title,

            @Size(max = 2000, message = "A descrição deve ter no máximo 2000 caracteres.")
            String description,

            @DecimalMin(value = "0.01", message = "O preço deve ser maior que zero.")
            @DecimalMax(value = "99999999.99", message = "O preço deve ser no máximo 99.999.999,99.")
            BigDecimal price,

            ServiceCategory category,

            Boolean active) {
    }

    public record ServiceRequestCreateRequest(
            @NotNull(message = "O serviço é obrigatório.")
            @Positive(message = "O serviço deve ser um id positivo.")
            Long serviceId,

            @Future(message = "A data agendada deve estar no futuro.")
            LocalDateTime scheduledAt,

            @Size(max = 1000, message = "As observações devem ter no máximo 1000 caracteres.")
            String notes) {
    }

    public record StatusChangeRequest(
            @NotNull(message = "O status é obrigatório.")
            RequestStatus status) {
    }

    public record ReviewCreateRequest(
            @NotNull(message = "A nota é obrigatória.")
            @Min(value = 1, message = "A nota deve ser de 1 a 5.")
            @Max(value = 5, message = "A nota deve ser de 1 a 5.")
            Short rating,

            @Size(max = 1000, message = "O comentário deve ter no máximo 1000 caracteres.")
            String comment) {
    }
}
