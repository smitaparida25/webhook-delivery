package com.example.Webhook_delivery.repository;

import com.example.Webhook_delivery.entity.Endpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EndpointRepository extends JpaRepository<Endpoint, Integer> {
    Optional<Endpoint> getEndpointById(Long id);
}
