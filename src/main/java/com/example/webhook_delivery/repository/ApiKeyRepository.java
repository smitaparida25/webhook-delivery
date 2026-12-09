package com.example.Webhook_delivery.repository;

import com.example.Webhook_delivery.entity.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {
    Optional<ApiKey> findByIdAndUserId(Long id, Long userId);
    List<ApiKey> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<ApiKey> findByKeyHash(String keyHash);
}
