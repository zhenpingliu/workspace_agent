package com.example.agentpoc.llm;

public interface LlmClient {

    String generate(String systemPrompt, String userPrompt, String traceId);
}
