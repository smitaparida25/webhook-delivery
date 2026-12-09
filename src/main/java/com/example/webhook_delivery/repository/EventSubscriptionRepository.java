package com.example.Webhook_delivery.repository;

import com.example.Webhook_delivery.entity.EventSubscription;
import com.example.Webhook_delivery.enums.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventSubscriptionRepository extends JpaRepository<EventSubscription, Long> {
    List<EventSubscription> findAllByEndpointId(Long endpointId);
    List<EventSubscription> findAllByEndpointIdIn(List<Long> endpointIds);
    void deleteAllByEndpointId(Long endpointId);
    List<EventSubscription> findAllByEndpointUserIdAndEndpointActiveTrueAndEventType(Long userId, EventType eventType);
}
