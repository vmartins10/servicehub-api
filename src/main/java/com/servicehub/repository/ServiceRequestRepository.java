package com.servicehub.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.servicehub.model.RequestStatus;
import com.servicehub.model.ServiceRequest;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {

    /**
     * Listagem de ordens (Mapa §6.4): ADMIN vê todas; os demais só as ordens
     * em que participam (cliente ou prestador do serviço). Filtros: status e
     * role=client|provider.
     */
    @Query("""
            SELECT r FROM ServiceRequest r
            WHERE (:isAdmin = true
                   OR r.client.id = :userId
                   OR r.service.provider.id = :userId)
              AND (:status IS NULL OR r.status = :status)
              AND (:role IS NULL
                   OR (:role = 'client' AND r.client.id = :userId)
                   OR (:role = 'provider' AND r.service.provider.id = :userId))
            """)
    Page<ServiceRequest> listForUser(
            @Param("userId") Long userId,
            @Param("isAdmin") boolean isAdmin,
            @Param("status") RequestStatus status,
            @Param("role") String role,
            Pageable pageable);

    /** Ordens ativas de um serviço (RN10: bloqueiam a exclusão do serviço). */
    @Query("""
            SELECT COUNT(r) FROM ServiceRequest r
            WHERE r.service.id = :serviceId
              AND r.status IN ('PENDING', 'ACCEPTED', 'IN_PROGRESS')
            """)
    long countActiveByServiceId(@Param("serviceId") Long serviceId);

    /** Ordens ativas em que o usuário participa (RN10: bloqueiam a exclusão do usuário). */
    @Query("""
            SELECT COUNT(r) FROM ServiceRequest r
            WHERE (r.client.id = :userId OR r.service.provider.id = :userId)
              AND r.status IN ('PENDING', 'ACCEPTED', 'IN_PROGRESS')
            """)
    long countActiveByUserId(@Param("userId") Long userId);
}
