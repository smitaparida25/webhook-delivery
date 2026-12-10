package com.example.Webhook_delivery.service;

import com.example.Webhook_delivery.dto.request.EndpointRequest;
import com.example.Webhook_delivery.entity.Endpoint;
import com.example.Webhook_delivery.entity.EventSubscription;
import com.example.Webhook_delivery.entity.User;
import com.example.Webhook_delivery.enums.EventType;
import com.example.Webhook_delivery.repository.EndpointRepository;
import com.example.Webhook_delivery.repository.EventSubscriptionRepository;
import com.example.Webhook_delivery.repository.UserRepository;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EndpointService {

    private final EndpointRepository endpointRepository;
    private final EventSubscriptionRepository eventSubscriptionRepository;
    private final UserRepository userRepository;

    @Getter
    @AllArgsConstructor
    public static class EndpointResponse {
        private Long id;
        private String url;
        private String secret;
        private Long userId;
        private boolean active;
        private List<EventType> eventTypes;
    }

    @Transactional
    public EndpointResponse createEndpoint(Long userId, EndpointRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        String validUrl = validateUrl(request.getUrl());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Endpoint endpoint = Endpoint.builder()
                .url(validUrl)
                .secret(UUID.randomUUID().toString().replace("-", ""))
                .user(user)
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        Endpoint saved = endpointRepository.save(endpoint);
        List<EventType> savedTypes = saveSubscriptions(saved, request.getEventTypes());

        return new EndpointResponse(saved.getId(), saved.getUrl(), saved.getSecret(), user.getId(), saved.isActive(), savedTypes);
    }

    @Transactional(readOnly = true)
    public List<EndpointResponse> getEndpointsByUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        List<Endpoint> endpoints = endpointRepository.findAllByUserId(userId);
        return toResponses(endpoints, userId);
    }

    @Transactional(readOnly = true)
    public EndpointResponse getEndpointById(Long endpointId, Long userId) {
        Endpoint endpoint = endpointRepository.findByIdAndUserId(endpointId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Endpoint not found"));

        List<EventType> eventTypes = eventSubscriptionRepository.findAllByEndpointId(endpoint.getId()).stream()
                .map(EventSubscription::getEventType)
                .toList();

        return new EndpointResponse(endpoint.getId(), endpoint.getUrl(), endpoint.getSecret(), userId, endpoint.isActive(), eventTypes);
    }

    @Transactional
    public EndpointResponse updateEndpoint(Long endpointId, Long userId, EndpointRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        Endpoint endpoint = endpointRepository.findByIdAndUserId(endpointId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Endpoint not found"));

        if (request.getUrl() != null) {
            endpoint.setUrl(validateUrl(request.getUrl()));
        }

        if (request.getActive() != null) {
            endpoint.setActive(request.getActive());
        }

        Endpoint saved = endpointRepository.save(endpoint);

        List<EventType> eventTypes;
        if (request.getEventTypes() != null) {
            eventSubscriptionRepository.deleteAllByEndpointId(saved.getId());
            eventTypes = saveSubscriptions(saved, request.getEventTypes());
        } else {
            eventTypes = eventSubscriptionRepository.findAllByEndpointId(saved.getId()).stream()
                    .map(EventSubscription::getEventType)
                    .toList();
        }

        return new EndpointResponse(saved.getId(), saved.getUrl(), saved.getSecret(), userId, saved.isActive(), eventTypes);
    }

    @Transactional
    public void deleteEndpoint(Long endpointId, Long userId) {
        Endpoint endpoint = endpointRepository.findByIdAndUserId(endpointId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Endpoint not found"));

        eventSubscriptionRepository.deleteAllByEndpointId(endpoint.getId());
        endpointRepository.delete(endpoint);
    }

    @Transactional(readOnly = true)
    public List<EndpointResponse> getMatchingEndpoints(Long userId, EventType eventType) {
        if (eventType == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event type is required");
        }

        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        List<Endpoint> endpoints = eventSubscriptionRepository
                .findAllByEndpointUserIdAndEndpointActiveTrueAndEventType(userId, eventType)
                .stream()
                .map(EventSubscription::getEndpoint)
                .distinct()
                .toList();

        return toResponses(endpoints, userId);
    }

    private List<EventType> saveSubscriptions(Endpoint endpoint, List<EventType> eventTypes) {
        if (eventTypes == null || eventTypes.isEmpty()) {
            return Collections.emptyList();
        }

        List<EventType> distinctTypes = eventTypes.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        List<EventSubscription> subscriptions = distinctTypes.stream()
                .map(type -> EventSubscription.builder()
                        .endpoint(endpoint)
                        .eventType(type)
                        .build())
                .toList();

        eventSubscriptionRepository.saveAll(subscriptions);
        return distinctTypes;
    }

    private List<EndpointResponse> toResponses(List<Endpoint> endpoints, Long userId) {
        if (endpoints.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> endpointIds = endpoints.stream()
                .map(Endpoint::getId)
                .toList();

        Map<Long, List<EventType>> typesByEndpointId = eventSubscriptionRepository.findAllByEndpointIdIn(endpointIds)
                .stream()
                .collect(Collectors.groupingBy(
                        sub -> sub.getEndpoint().getId(),
                        Collectors.mapping(EventSubscription::getEventType, Collectors.toList())
                ));

        return endpoints.stream()
                .map(endpoint -> new EndpointResponse(
                        endpoint.getId(),
                        endpoint.getUrl(),
                        endpoint.getSecret(),
                        userId,
                        endpoint.isActive(),
                        typesByEndpointId.getOrDefault(endpoint.getId(), Collections.emptyList())
                ))
                .toList();
    }

    private String validateUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "URL is required");
        }

        String trimmed = rawUrl.trim();
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if ((!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))
                    || uri.getHost() == null || uri.getHost().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook URL");
            }
            return trimmed;
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook URL");
        }
    }
}
