package com.example.Webhook_delivery.service;

import com.example.Webhook_delivery.dto.request.EndpointRequest;
import com.example.Webhook_delivery.entity.Endpoint;
import com.example.Webhook_delivery.repository.EndpointRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EndpointService {
    private final EndpointRepository endpointRepository;

    public Endpoint findEndpointById(EndpointRequest endpointRequest) {

    }
}
