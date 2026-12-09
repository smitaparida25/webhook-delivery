package com.example.Webhook_delivery.dto.request;

import com.example.Webhook_delivery.enums.EventType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class EndpointRequest {
    private String url;
    private Long endpointId;
    private List<EventType> eventTypes;
    private Boolean active;
}
