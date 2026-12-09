package com.example.Webhook_delivery.entity;

import com.example.Webhook_delivery.enums.EventType;
import jakarta.persistence.*;

@Entity
public class EventSubscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Enumerated(EnumType.STRING)
    private EventType eventType;

    @JoinColumn(name = "endpoint")
    @ManyToOne
    private Endpoint endpoint;
}
