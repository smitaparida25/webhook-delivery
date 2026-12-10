package com.example.Webhook_delivery.controller;

import com.example.Webhook_delivery.dto.request.EventRequest;
import com.example.Webhook_delivery.service.EventService;
import com.example.Webhook_delivery.service.EventService.EventResponse;
import com.example.Webhook_delivery.service.WebhookDeliveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final WebhookDeliveryService webhookDeliveryService;

    @PostMapping
    public ResponseEntity<EventResponse> createEvent(
            @RequestBody EventRequest eventRequest,
            @RequestParam(defaultValue = "false") boolean enqueue
    ) {
        EventResponse created = eventService.createEvent(eventRequest);
        if (enqueue) {
            webhookDeliveryService.enqueueEvent(created.getId());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<EventResponse>> getEventsByUser(@RequestParam Long userId) {
        return ResponseEntity.ok(eventService.getEventsByUser(userId));
    }
}
