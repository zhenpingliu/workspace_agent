package com.example.agentpoc.llm;

import com.example.agentpoc.config.LlmProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiCompatibleLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleLlmClient.class);

    private final LlmProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAiCompatibleLlmClient(LlmProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
            .build();
    }

    @Override
    public String generate(String systemPrompt, String userPrompt, String traceId) {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            return "[mock:" + traceId + "] " + userPrompt;
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(properties.getBaseUrl()))
                .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                .header("Content-Type", "application/json; charset=utf-8")
                .header("Authorization", "Bearer " + properties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(buildBody(systemPrompt, userPrompt), StandardCharsets.UTF_8))
                .build();

            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            String responseBody = decodeResponseBody(response.body());
            if (response.statusCode() / 100 != 2) {
                log.warn("traceId={} llm call failed, status={}, body={}", traceId, response.statusCode(), responseBody);
                return "[fallback] LLM call failed with status " + response.statusCode();
            }
            return extractContent(responseBody);
        } catch (Exception ex) {
            log.warn("traceId={} llm call exception: {}", traceId, ex.getMessage());
            return "[fallback] LLM unavailable: " + ex.getMessage();
        }
    }

    private String decodeResponseBody(byte[] bodyBytes) {
        String utf8 = new String(bodyBytes, StandardCharsets.UTF_8);
        if (!utf8.contains("\uFFFD")) {
            return utf8;
        }

        Charset gb18030 = Charset.forName("GB18030");
        String gbText = new String(bodyBytes, gb18030);
        if (!gbText.contains("\uFFFD")) {
            return gbText;
        }
        return utf8;
    }

    private String buildBody(String systemPrompt, String userPrompt) throws IOException {
        Map<String, Object> payload = new HashMap<>();
        payload.put("model", properties.getModel());
        payload.put("temperature", 0.2);
        payload.put("messages", List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)
        ));
        return objectMapper.writeValueAsString(payload);
    }

    private String extractContent(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
        if (contentNode.isMissingNode() || contentNode.isNull()) {
            return "[fallback] empty LLM content";
        }
        return contentNode.asText();
    }
}
