package com.example.Webhook_delivery.repository;

import com.example.Webhook_delivery.entity.DeliveryAttempt;
import com.example.Webhook_delivery.enums.DeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DeliveryAttemptRepository extends JpaRepository<DeliveryAttempt, Long> {
    List<DeliveryAttempt> findAllByEventIdOrderByAttemptNumberAsc(Long eventId);
    int countByEventIdAndEndpointId(Long eventId, Long endpointId);
    List<DeliveryAttempt> findAllByStatusAndNextRetryAtBefore(DeliveryStatus status, LocalDateTime time);
}
