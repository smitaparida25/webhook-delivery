package com.example.Webhook_delivery.controller;

import com.example.Webhook_delivery.service.WebhookDeliveryService;
import com.example.Webhook_delivery.service.WebhookDeliveryService.DeliveryAttemptResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/deliveries")
@RequiredArgsConstructor
public class WebhookDeliveryController {

    private final WebhookDeliveryService webhookDeliveryService;

    @PostMapping("/enqueue/{eventId}")
    public ResponseEntity<List<DeliveryAttemptResponse>> enqueueEvent(@PathVariable Long eventId) {
        return ResponseEntity.ok(webhookDeliveryService.enqueueEvent(eventId));
    }

    @PostMapping("/{attemptId}/deliver")
    public ResponseEntity<DeliveryAttemptResponse> deliver(@PathVariable Long attemptId) {
        return ResponseEntity.ok(webhookDeliveryService.deliver(attemptId));
    }

    @PostMapping("/retry")
    public ResponseEntity<Void> retryFailedDeliveries() {
        webhookDeliveryService.retryFailedDeliveries();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{attemptId}/replay")
    public ResponseEntity<DeliveryAttemptResponse> replayDelivery(@PathVariable Long attemptId) {
        return ResponseEntity.ok(webhookDeliveryService.replayDelivery(attemptId));
    }

    @GetMapping("/event/{eventId}")
    public ResponseEntity<List<DeliveryAttemptResponse>> getDeliveryAttempts(@PathVariable Long eventId) {
        return ResponseEntity.ok(webhookDeliveryService.getDeliveryAttempts(eventId));
    }
}
