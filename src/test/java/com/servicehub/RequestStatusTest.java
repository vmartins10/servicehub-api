package com.servicehub;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.servicehub.model.RequestStatus;

/** RN08 — máquina de estados da ordem (Mapa §4). */
class RequestStatusTest {

    @Test
    @DisplayName("RN08: PENDING aceita ACCEPTED e CANCELLED, e nada mais")
    void pendingTransitions() {
        assertTrue(RequestStatus.PENDING.canTransitionTo(RequestStatus.ACCEPTED));
        assertTrue(RequestStatus.PENDING.canTransitionTo(RequestStatus.CANCELLED));
        assertFalse(RequestStatus.PENDING.canTransitionTo(RequestStatus.IN_PROGRESS));
        assertFalse(RequestStatus.PENDING.canTransitionTo(RequestStatus.COMPLETED));
        assertFalse(RequestStatus.PENDING.canTransitionTo(RequestStatus.PENDING));
    }

    @Test
    @DisplayName("RN08: ACCEPTED aceita IN_PROGRESS e CANCELLED, e nada mais")
    void acceptedTransitions() {
        assertTrue(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.IN_PROGRESS));
        assertTrue(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.CANCELLED));
        assertFalse(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.COMPLETED));
        assertFalse(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.PENDING));
    }

    @Test
    @DisplayName("RN08: IN_PROGRESS só aceita COMPLETED")
    void inProgressTransitions() {
        assertTrue(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.COMPLETED));
        assertFalse(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.CANCELLED));
        assertFalse(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.ACCEPTED));
    }

    @Test
    @DisplayName("RN08: COMPLETED e CANCELLED são terminais")
    void terminalStates() {
        for (RequestStatus target : RequestStatus.values()) {
            assertFalse(RequestStatus.COMPLETED.canTransitionTo(target));
            assertFalse(RequestStatus.CANCELLED.canTransitionTo(target));
        }
    }
}
