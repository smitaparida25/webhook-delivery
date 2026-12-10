package com.example.Webhook_delivery.repository;

import com.example.Webhook_delivery.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findAllByUserIdOrderByTimestampDesc(Long userId);
}
