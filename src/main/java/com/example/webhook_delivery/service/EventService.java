package com.example.Webhook_delivery.service;

import com.example.Webhook_delivery.dto.request.EventRequest;
import com.example.Webhook_delivery.entity.Endpoint;
import com.example.Webhook_delivery.entity.Event;
import com.example.Webhook_delivery.repository.EndpointRepository;
import com.example.Webhook_delivery.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final EndpointRepository endpointRepository;
    // create an event
    public void createEvent(EventRequest eventRequest) {
        // valid event type
        if (eventRequest.getEventType() == null) {
            throw new RuntimeException("Invalid event type");
        }

        // valid endpoint
        Endpoint endpoint = endpointRepository.getEndpointById(eventRequest.getEndpointId()).orElse(null);

        if(endpoint == null){
            throw new RuntimeException("Event or Endpoint not found");
        }

        Event event = new Event();

        event.setEndpoint(endpoint);
        event.setEventType(eventRequest.getEventType());

        eventRepository.save(event);
    }
}
