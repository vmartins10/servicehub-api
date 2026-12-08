package com.servicehub.model;

import java.util.Set;

/**
 * Máquina de estados da ordem de serviço (Mapa §4).
 * COMPLETED e CANCELLED são terminais. Quem pode executar cada transição
 * é verificado na camada de serviço, não aqui.
 */
public enum RequestStatus {
    PENDING,
    ACCEPTED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    /** Transições válidas a partir deste estado. */
    public boolean canTransitionTo(RequestStatus target) {
        return switch (this) {
            case PENDING -> target == ACCEPTED || target == CANCELLED;
            case ACCEPTED -> target == IN_PROGRESS || target == CANCELLED;
            case IN_PROGRESS -> target == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    /** Estados que ainda contam como "ordem ativa" (RN10). */
    public static final Set<RequestStatus> ACTIVE = Set.of(PENDING, ACCEPTED, IN_PROGRESS);
}
