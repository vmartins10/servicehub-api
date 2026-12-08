package com.servicehub.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.servicehub.model.Role;
import com.servicehub.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Quantos ADMINs ativos existem (RN10/RN11: não apagar o último). */
    long countByRoleAndActiveTrue(Role role);
}
