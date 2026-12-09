package com.example.Webhook_delivery.dto.request;

import lombok.Getter;

@Getter
public class EndpointRequest {
    private String url;
    private Long endpointId;
}
