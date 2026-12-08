package com.servicehub.repository;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.servicehub.model.ServiceCategory;
import com.servicehub.model.ServiceOffering;

public interface ServiceOfferingRepository extends JpaRepository<ServiceOffering, Long> {

    /**
     * Catálogo público: só serviços ativos, com os filtros do Mapa §6.3
     * (category, providerId, minPrice, maxPrice, q no título).
     */
    @Query("""
            SELECT s FROM ServiceOffering s
            WHERE s.active = true
              AND (:category IS NULL OR s.category = :category)
              AND (:providerId IS NULL OR s.provider.id = :providerId)
              AND (:minPrice IS NULL OR s.price >= :minPrice)
              AND (:maxPrice IS NULL OR s.price <= :maxPrice)
              AND (:q IS NULL OR LOWER(s.title) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<ServiceOffering> searchActive(
            @Param("category") ServiceCategory category,
            @Param("providerId") Long providerId,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("q") String q,
            Pageable pageable);

    java.util.List<ServiceOffering> findByProviderId(Long providerId);
}
