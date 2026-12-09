package com.example.Webhook_delivery.repository;

import com.example.Webhook_delivery.entity.Endpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EndpointRepository extends JpaRepository<Endpoint, Long> {
    Optional<Endpoint> getEndpointById(Long id);
    Optional<Endpoint> findByIdAndUserId(Long id, Long userId);
    List<Endpoint> findAllByUserId(Long userId);
}
