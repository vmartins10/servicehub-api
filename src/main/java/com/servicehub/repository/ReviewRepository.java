package com.servicehub.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.servicehub.model.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    /** Já existe avaliação para esta ordem? (RN09: no máximo uma por ordem.) */
    boolean existsByRequestId(Long requestId);

    Optional<Review> findByRequestId(Long requestId);

    /** Avaliações públicas de um serviço, via ordem → serviço. */
    @Query("SELECT r FROM Review r WHERE r.request.service.id = :serviceId")
    Page<Review> findByServiceId(@Param("serviceId") Long serviceId, Pageable pageable);
}
