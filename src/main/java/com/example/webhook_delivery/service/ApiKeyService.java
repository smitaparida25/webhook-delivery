package com.example.Webhook_delivery.service;

import com.example.Webhook_delivery.entity.ApiKey;
import com.example.Webhook_delivery.entity.User;
import com.example.Webhook_delivery.repository.ApiKeyRepository;
import com.example.Webhook_delivery.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private static final String KEY_PREFIX = "whk_";
    private static final int KEY_BYTE_LENGTH = 32;
    private static final int VISIBLE_PREFIX_LENGTH = 12;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ApiKeyRepository apiKeyRepository;
    private final UserRepository userRepository;

    public record ApiKeyResponse(Long id, String keyPrefix, String rawKey, boolean revoked, LocalDateTime createdAt) {
    }

    private record GeneratedKey(String rawKey, String prefix, String hash) {
    }

    @Transactional
    public ApiKeyResponse createApiKey(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        GeneratedKey generated = generateKey();
        ApiKey apiKey = ApiKey.builder()
                .user(user)
                .keyHash(generated.hash())
                .keyPrefix(generated.prefix())
                .build();

        ApiKey saved = apiKeyRepository.save(apiKey);
        return toResponse(saved, generated.rawKey());
    }

    @Transactional(readOnly = true)
    public List<ApiKeyResponse> getApiKeysByUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        return apiKeyRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(apiKey -> toResponse(apiKey, null))
                .toList();
    }

    @Transactional
    public ApiKeyResponse updateApiKey(Long apiKeyId, Long userId) {
        ApiKey apiKey = apiKeyRepository.findByIdAndUserId(apiKeyId, userId)
                .orElseThrow(() -> new RuntimeException("API key not found"));

        GeneratedKey generated = generateKey();
        apiKey.setKeyHash(generated.hash());
        apiKey.setKeyPrefix(generated.prefix());

        ApiKey saved = apiKeyRepository.save(apiKey);
        return toResponse(saved, generated.rawKey());
    }

    @Transactional
    public void revokeApiKey(Long apiKeyId, Long userId) {
        ApiKey apiKey = apiKeyRepository.findByIdAndUserId(apiKeyId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API key not found"));

        apiKey.setRevoked(true);
        apiKeyRepository.save(apiKey);
    }

    @Transactional
    public void deleteApiKey(Long apiKeyId, Long userId) {
        ApiKey apiKey = apiKeyRepository.findByIdAndUserId(apiKeyId, userId)
                .orElseThrow(() -> new RuntimeException("API key not found"));

        apiKeyRepository.delete(apiKey);
    }

    private ApiKeyResponse toResponse(ApiKey apiKey, String rawKey) {
        return new ApiKeyResponse(apiKey.getId(), apiKey.getKeyPrefix(), rawKey, apiKey.isRevoked(), apiKey.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public User validateApiKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank() || !rawKey.startsWith(KEY_PREFIX)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid API key");
        }

        String keyHash = sha256Hex(rawKey.trim());
        ApiKey apiKey = apiKeyRepository.findByKeyHash(keyHash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid API key"));

        if (apiKey.isRevoked()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "API key is revoked");
        }

        User user = apiKey.getUser();
        user.getEmail();
        return user;
    }

    private GeneratedKey generateKey() {
        byte[] randomBytes = new byte[KEY_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawKey = KEY_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        String prefix = rawKey.substring(0, Math.min(VISIBLE_PREFIX_LENGTH, rawKey.length()));
        String hash = sha256Hex(rawKey);
        return new GeneratedKey(rawKey, prefix, hash);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
