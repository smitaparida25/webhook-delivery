package com.example.Webhook_delivery.controller;

import com.example.Webhook_delivery.dto.request.EndpointRequest;
import com.example.Webhook_delivery.enums.EventType;
import com.example.Webhook_delivery.service.EndpointService;
import com.example.Webhook_delivery.service.EndpointService.EndpointResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/endpoints")
@RequiredArgsConstructor
public class EndpointController {

    private final EndpointService endpointService;

    @PostMapping
    public ResponseEntity<EndpointResponse> createEndpoint(
            @RequestParam Long userId,
            @RequestBody EndpointRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(endpointService.createEndpoint(userId, request));
    }

    @GetMapping
    public ResponseEntity<List<EndpointResponse>> getEndpointsByUser(@RequestParam Long userId) {
        return ResponseEntity.ok(endpointService.getEndpointsByUser(userId));
    }

    @GetMapping("/{endpointId}")
    public ResponseEntity<EndpointResponse> getEndpointById(
            @PathVariable Long endpointId,
            @RequestParam Long userId
    ) {
        return ResponseEntity.ok(endpointService.getEndpointById(endpointId, userId));
    }

    @PutMapping("/{endpointId}")
    public ResponseEntity<EndpointResponse> updateEndpoint(
            @PathVariable Long endpointId,
            @RequestParam Long userId,
            @RequestBody EndpointRequest request
    ) {
        return ResponseEntity.ok(endpointService.updateEndpoint(endpointId, userId, request));
    }

    @DeleteMapping("/{endpointId}")
    public ResponseEntity<Void> deleteEndpoint(
            @PathVariable Long endpointId,
            @RequestParam Long userId
    ) {
        endpointService.deleteEndpoint(endpointId, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/match")
    public ResponseEntity<List<EndpointResponse>> getMatchingEndpoints(
            @RequestParam Long userId,
            @RequestParam EventType eventType
    ) {
        return ResponseEntity.ok(endpointService.getMatchingEndpoints(userId, eventType));
    }
}
