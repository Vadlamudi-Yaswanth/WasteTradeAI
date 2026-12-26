package com.example.SARVAM_AI_HACK.repository;

import com.example.SARVAM_AI_HACK.entity.Business;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BusinessRepository extends JpaRepository<Business, UUID> {
}
