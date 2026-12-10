package com.example.Webhook_delivery.dto.request;

import com.example.Webhook_delivery.enums.EventType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EventRequest {
    private Long userId;
    private Long endpointId;
    private EventType eventType;
    private String payload;
}
