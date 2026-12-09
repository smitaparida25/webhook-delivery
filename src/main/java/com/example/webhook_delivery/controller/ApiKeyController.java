package com.example.Webhook_delivery.controller;

import com.example.Webhook_delivery.entity.User;
import com.example.Webhook_delivery.service.ApiKeyService;
import com.example.Webhook_delivery.service.ApiKeyService.ApiKeyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/api-keys")
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    @PostMapping
    public ResponseEntity<ApiKeyResponse> createApiKey(@RequestParam Long userId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(apiKeyService.createApiKey(userId));
    }

    @PutMapping("/{apiKeyId}")
    public ResponseEntity<ApiKeyResponse> updateApiKey(@PathVariable Long apiKeyId, @RequestParam Long userId) {
        return ResponseEntity.ok(apiKeyService.updateApiKey(apiKeyId, userId));
    }

    @GetMapping
    public ResponseEntity<List<ApiKeyResponse>> getApiKeysByUser(@RequestParam Long userId) {
        return ResponseEntity.ok(apiKeyService.getApiKeysByUser(userId));
    }

    @PatchMapping("/{apiKeyId}/revoke")
    public ResponseEntity<Void> revokeApiKey(@PathVariable Long apiKeyId, @RequestParam Long userId) {
        apiKeyService.revokeApiKey(apiKeyId, userId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{apiKeyId}")
    public ResponseEntity<Void> deleteApiKey(@PathVariable Long apiKeyId, @RequestParam Long userId) {
        apiKeyService.deleteApiKey(apiKeyId, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateApiKey(@RequestHeader("X-API-Key") String apiKey) {
        User user = apiKeyService.validateApiKey(apiKey);
        return ResponseEntity.ok(Map.of("valid", true, "userId", user.getId()));
    }
}
