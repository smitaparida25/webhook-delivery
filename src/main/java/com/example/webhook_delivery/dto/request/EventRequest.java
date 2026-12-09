package com.example.Webhook_delivery.dto.request;

import com.example.Webhook_delivery.enums.EventType;
import lombok.Getter;

@Getter
public class EventRequest {
    private Long endpointId;
    private EventType eventType;
}
