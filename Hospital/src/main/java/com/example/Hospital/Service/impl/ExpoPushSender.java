package com.example.Hospital.Service.impl;

import com.example.Hospital.Service.PushSender;
import com.example.Hospital.model.enums.PushResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Sends pushes via the Expo Push API ({@code https://exp.host/--/api/v2/push/send}).
 * Device tokens must be Expo push tokens obtained with {@code getExpoPushTokenAsync}.
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "app.push", name = "enabled", havingValue = "true")
public class ExpoPushSender implements PushSender {

    private static final URI EXPO_PUSH_URL =
            URI.create("https://exp.host/--/api/v2/push/send");
    private static final int MAX_TITLE = 64;
    private static final int MAX_BODY = 120;
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String accessToken;

    public ExpoPushSender(
            @Value("${app.push.expo-access-token:}") String accessToken) {
        this.accessToken = accessToken == null ? "" : accessToken.trim();
    }

    @Override
    public PushResult send(String deviceToken, String title, String body) {
        return send(deviceToken, title, body, Map.of());
    }

    @Override
    public PushResult send(
            String deviceToken, String title, String body, Map<String, String> data) {
        return send(deviceToken, title, body, data, null);
    }

    @Override
    public PushResult send(
            String deviceToken,
            String title,
            String body,
            Map<String, String> data,
            String imageUrl) {
        if (deviceToken == null || deviceToken.isBlank()) {
            return PushResult.FAILED;
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("to", deviceToken.trim());
        payload.put("title", clamp(title, MAX_TITLE));
        payload.put("body", clamp(body, MAX_BODY));
        payload.put("sound", "default");
        payload.put("priority", "high");
        payload.put("channelId", "default");
        if (imageUrl != null && !imageUrl.isBlank()) {
            payload.put("mutableContent", true);
            payload.put("richContent", Map.of("image", imageUrl.trim()));
        }
        if (data != null && !data.isEmpty()) {
            payload.put("data", data);
        }

        try {
            String json = objectMapper.writeValueAsString(List.of(payload));
            HttpRequest.Builder builder = HttpRequest.newBuilder(EXPO_PUSH_URL)
                    .timeout(TIMEOUT)
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json));
            if (!accessToken.isEmpty()) {
                builder.header("Authorization", "Bearer " + accessToken);
            }

            HttpResponse<String> response =
                    httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                log.warn("Expo push HTTP {} for token tail {}", response.statusCode(), tail(deviceToken));
                return PushResult.FAILED;
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode dataNode = root.path("data");
            JsonNode ticket = dataNode.isArray() ? dataNode.path(0) : dataNode;
            String status = ticket.path("status").asText("");
            if ("ok".equals(status) || (!status.isEmpty() && !"error".equals(status))) {
                log.debug("Expo push accepted for token tail {}", tail(deviceToken));
                return PushResult.SENT;
            }
            String error = ticket.path("details").path("error").asText(ticket.path("message").asText());
            if ("DeviceNotRegistered".equals(error)) {
                return PushResult.INVALID_TOKEN;
            }
            log.warn("Expo push ticket error {} for token tail {}", error, tail(deviceToken));
            return PushResult.FAILED;
        } catch (Exception e) {
            log.warn("Expo push failed for token tail {}: {}", tail(deviceToken), e.toString());
            return PushResult.FAILED;
        }
    }

    private static String clamp(String value, int max) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > max ? trimmed.substring(0, max - 1) + "…" : trimmed;
    }

    private static String tail(String token) {
        String t = token.trim();
        return t.length() <= 8 ? t : t.substring(t.length() - 8);
    }
}