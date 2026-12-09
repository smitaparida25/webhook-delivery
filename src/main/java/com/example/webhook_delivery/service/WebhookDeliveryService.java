package com.example.Webhook_delivery.service;

import com.example.Webhook_delivery.entity.DeliveryAttempt;
import com.example.Webhook_delivery.entity.Endpoint;
import com.example.Webhook_delivery.entity.Event;
import com.example.Webhook_delivery.entity.EventSubscription;
import com.example.Webhook_delivery.enums.DeliveryStatus;
import com.example.Webhook_delivery.repository.DeliveryAttemptRepository;
import com.example.Webhook_delivery.repository.EventRepository;
import com.example.Webhook_delivery.repository.EventSubscriptionRepository;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class WebhookDeliveryService {

    private static final int MAX_RETRIES = 5;
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final EventRepository eventRepository;
    private final EventSubscriptionRepository eventSubscriptionRepository;
    private final DeliveryAttemptRepository deliveryAttemptRepository;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @Getter
    @AllArgsConstructor
    public static class DeliveryAttemptResponse {
        private Long id;
        private Long eventId;
        private Long endpointId;
        private String endpointUrl;
        private DeliveryStatus status;
        private int attemptNumber;
        private Integer responseStatus;
        private String responseBody;
        private LocalDateTime nextRetryAt;
        private LocalDateTime deliveredAt;
        private LocalDateTime createdAt;
    }

    @Transactional
    public List<DeliveryAttemptResponse> enqueueEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        Set<Endpoint> targets = new LinkedHashSet<>();
        if (event.getUser() != null && event.getEventType() != null) {
            eventSubscriptionRepository
                    .findAllByEndpointUserIdAndEndpointActiveTrueAndEventType(
                            event.getUser().getId(),
                            event.getEventType()
                    )
                    .stream()
                    .map(EventSubscription::getEndpoint)
                    .forEach(targets::add);
        }

        if (event.getEndpoint() != null && event.getEndpoint().isActive()) {
            targets.add(event.getEndpoint());
        }

        if (targets.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No matching active endpoints found");
        }

        List<DeliveryAttemptResponse> responses = new ArrayList<>();
        for (Endpoint endpoint : targets) {
            int nextAttempt = deliveryAttemptRepository.countByEventIdAndEndpointId(event.getId(), endpoint.getId()) + 1;
            DeliveryAttempt attempt = DeliveryAttempt.builder()
                    .event(event)
                    .endpoint(endpoint)
                    .status(DeliveryStatus.PENDING)
                    .attemptNumber(nextAttempt)
                    .build();

            DeliveryAttempt saved = deliveryAttemptRepository.save(attempt);
            responses.add(deliver(saved.getId()));
        }

        return responses;
    }

    @Transactional
    public DeliveryAttemptResponse deliver(Long attemptId) {
        DeliveryAttempt attempt = deliveryAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery attempt not found"));

        Event event = attempt.getEvent();
        Endpoint endpoint = attempt.getEndpoint();
        String payload = buildPayload(event);
        String secret = endpoint.getSecret() != null ? endpoint.getSecret() : "";
        String signature = signPayload(payload, secret);

        try {
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint.getUrl()))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .header("X-Webhook-Signature", signature);

            if (event.getEventType() != null) {
                requestBuilder.header("X-Webhook-Event", event.getEventType().name());
            }

            HttpResponse<String> response = httpClient.send(
                    requestBuilder.POST(HttpRequest.BodyPublishers.ofString(payload)).build(),
                    HttpResponse.BodyHandlers.ofString()
            );

            attempt.setResponseStatus(response.statusCode());
            attempt.setResponseBody(response.body());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                attempt.setStatus(DeliveryStatus.SUCCESS);
                attempt.setDeliveredAt(LocalDateTime.now());
                attempt.setNextRetryAt(null);
            } else {
                markFailed(attempt);
            }
        } catch (Exception e) {
            attempt.setResponseStatus(null);
            attempt.setResponseBody(e.getMessage());
            markFailed(attempt);
        }

        DeliveryAttempt saved = deliveryAttemptRepository.save(attempt);
        return toResponse(saved);
    }

    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void retryFailedDeliveries() {
        List<DeliveryAttempt> dueAttempts = deliveryAttemptRepository
                .findAllByStatusAndNextRetryAtBefore(DeliveryStatus.FAILED, LocalDateTime.now());

        for (DeliveryAttempt failedAttempt : dueAttempts) {
            failedAttempt.setNextRetryAt(null);
            deliveryAttemptRepository.save(failedAttempt);

            int nextAttempt = deliveryAttemptRepository.countByEventIdAndEndpointId(
                    failedAttempt.getEvent().getId(),
                    failedAttempt.getEndpoint().getId()
            ) + 1;

            DeliveryAttempt retry = DeliveryAttempt.builder()
                    .event(failedAttempt.getEvent())
                    .endpoint(failedAttempt.getEndpoint())
                    .status(DeliveryStatus.PENDING)
                    .attemptNumber(nextAttempt)
                    .build();

            DeliveryAttempt savedRetry = deliveryAttemptRepository.save(retry);
            deliver(savedRetry.getId());
        }
    }

    @Transactional
    public DeliveryAttemptResponse replayDelivery(Long attemptId) {
        DeliveryAttempt existing = deliveryAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery attempt not found"));

        int nextAttempt = deliveryAttemptRepository.countByEventIdAndEndpointId(
                existing.getEvent().getId(),
                existing.getEndpoint().getId()
        ) + 1;

        DeliveryAttempt replay = DeliveryAttempt.builder()
                .event(existing.getEvent())
                .endpoint(existing.getEndpoint())
                .status(DeliveryStatus.PENDING)
                .attemptNumber(nextAttempt)
                .build();

        DeliveryAttempt saved = deliveryAttemptRepository.save(replay);
        return deliver(saved.getId());
    }

    @Transactional(readOnly = true)
    public List<DeliveryAttemptResponse> getDeliveryAttempts(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
        }

        return deliveryAttemptRepository.findAllByEventIdOrderByAttemptNumberAsc(eventId).stream()
                .map(this::toResponse)
                .toList();
    }

    public String signPayload(String payload, String secret) {
        if (payload == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payload is required");
        }

        String key = secret == null ? "" : secret;
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec secretKeySpec = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
            mac.init(secretKeySpec);
            byte[] signatureBytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(signatureBytes);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign payload", e);
        }
    }

    private void markFailed(DeliveryAttempt attempt) {
        attempt.setStatus(DeliveryStatus.FAILED);
        if (attempt.getAttemptNumber() < MAX_RETRIES) {
            attempt.setNextRetryAt(LocalDateTime.now().plusSeconds(30L * attempt.getAttemptNumber()));
        } else {
            attempt.setNextRetryAt(null);
        }
    }

    private String buildPayload(Event event) {
        if (event.getPayload() != null && !event.getPayload().isBlank()) {
            return event.getPayload();
        }
        String type = event.getEventType() != null ? event.getEventType().name() : "UNKNOWN";
        return "{\"eventId\":" + event.getId() + ",\"eventType\":\"" + type + "\"}";
    }

    private DeliveryAttemptResponse toResponse(DeliveryAttempt attempt) {
        return new DeliveryAttemptResponse(
                attempt.getId(),
                attempt.getEvent().getId(),
                attempt.getEndpoint().getId(),
                attempt.getEndpoint().getUrl(),
                attempt.getStatus(),
                attempt.getAttemptNumber(),
                attempt.getResponseStatus(),
                attempt.getResponseBody(),
                attempt.getNextRetryAt(),
                attempt.getDeliveredAt(),
                attempt.getCreatedAt()
        );
    }
}
