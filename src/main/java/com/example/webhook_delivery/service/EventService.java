package com.example.Webhook_delivery.service;

import com.example.Webhook_delivery.dto.request.EventRequest;
import com.example.Webhook_delivery.entity.Endpoint;
import com.example.Webhook_delivery.entity.Event;
import com.example.Webhook_delivery.entity.User;
import com.example.Webhook_delivery.enums.EventType;
import com.example.Webhook_delivery.repository.EndpointRepository;
import com.example.Webhook_delivery.repository.EventRepository;
import com.example.Webhook_delivery.repository.UserRepository;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final EndpointRepository endpointRepository;
    private final UserRepository userRepository;

    @Getter
    @AllArgsConstructor
    public static class EventResponse {
        private Long id;
        private Long userId;
        private Long endpointId;
        private EventType eventType;
        private String payload;
        private LocalDateTime timestamp;
    }

    @Transactional
    public EventResponse createEvent(EventRequest eventRequest) {
        if (eventRequest == null || eventRequest.getEventType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event type is required");
        }

        Endpoint endpoint = null;
        if (eventRequest.getEndpointId() != null) {
            endpoint = endpointRepository.findById(eventRequest.getEndpointId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Endpoint not found"));
        }

        User user = null;
        if (eventRequest.getUserId() != null) {
            user = userRepository.findById(eventRequest.getUserId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        } else if (endpoint != null) {
            user = endpoint.getUser();
        }

        Event event = new Event();
        event.setUser(user);
        event.setEndpoint(endpoint);
        event.setEventType(eventRequest.getEventType());
        event.setPayload(eventRequest.getPayload());
        event.setTimestamp(LocalDateTime.now());

        Event saved = eventRepository.save(event);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getEventsByUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        return eventRepository.findAllByUserIdOrderByTimestampDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    private EventResponse toResponse(Event event) {
        return new EventResponse(
                event.getId(),
                event.getUser() != null ? event.getUser().getId() : null,
                event.getEndpoint() != null ? event.getEndpoint().getId() : null,
                event.getEventType(),
                event.getPayload(),
                event.getTimestamp()
        );
    }
}
