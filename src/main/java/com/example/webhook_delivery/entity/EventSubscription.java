package com.example.Webhook_delivery.entity;

import com.example.Webhook_delivery.enums.EventType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventSubscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private EventType eventType;

    @JoinColumn(name = "endpoint")
    @ManyToOne(fetch = FetchType.LAZY)
    private Endpoint endpoint;
}
