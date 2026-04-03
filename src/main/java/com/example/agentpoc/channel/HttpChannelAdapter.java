package com.example.agentpoc.channel;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.config.ChannelProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class HttpChannelAdapter {

    private final ChannelProperties properties;
    private final ObjectMapper objectMapper;
    private final Environment environment;
    private final HttpClient httpClient;

    public HttpChannelAdapter(ChannelProperties properties, ObjectMapper objectMapper, Environment environment) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.environment = environment;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(properties.getHttp().getConnectTimeoutMs()))
            .build();
    }

    public String execute(AgentRole role, AgentExecutionContext context) {
        try {
            AgentChannelRequest payload = new AgentChannelRequest();
            payload.setRole(role);
            payload.setContext(context);

            String resolvedBaseUrl = environment.resolvePlaceholders(properties.getHttp().getBaseUrl());

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(resolvedBaseUrl + "/internal/channel/execute"))
                .timeout(Duration.ofMillis(properties.getHttp().getReadTimeoutMs()))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("HTTP channel failed with status " + response.statusCode());
            }
            AgentChannelResponse parsed = objectMapper.readValue(response.body(), AgentChannelResponse.class);
            return parsed.getResult();
        } catch (Exception ex) {
            throw new IllegalStateException("HTTP channel execution failed for role " + role + ": " + ex.getMessage(), ex);
        }
    }
}
