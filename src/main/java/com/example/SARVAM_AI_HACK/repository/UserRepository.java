package com.example.SARVAM_AI_HACK.repository;

import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.entity.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);

    @Override
    @EntityGraph(attributePaths = "business")
    Page<User> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "business")
    Optional<User> findWithBusinessById(UUID id);

    long countByStatus(UserStatus status);
}
