package com.example.Webhook_delivery.controller;

import com.example.Webhook_delivery.dto.request.EventRequest;
import com.example.Webhook_delivery.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class EventController {
    private final EventService eventService;

    @PostMapping
    public ResponseEntity<String> createEvent(@RequestBody EventRequest eventRequest) {
        eventService.createEvent(eventRequest);
        return ResponseEntity.ok().build();
    }
}
