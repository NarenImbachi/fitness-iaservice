package com.fitness.iaservice.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class GeminiAIService {

    private final WebClient webClient;

    @Value("${gemini.api.base-url}") // Inyectamos la URL base
    private String geminiApiBaseUrl;

    @Value("${gemini.api.generate-content-endpoint}") // Inyectamos el endpoint específico
    private String geminiGenerateContentEndpoint;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    public GeminiAIService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public String getAnswer(String question) {
        Map<String, Object> requestBody = Map.of(
            "contents", new Object[]{
                Map.of("parts", new Object[]{
                    Map.of("text", question)
                })
            }
        );

        String response = webClient.post()
            .uri(geminiApiBaseUrl + geminiGenerateContentEndpoint)
            .header("Content-Type", "application/json")
            .header("X-goog-api-key", geminiApiKey)
            .bodyValue(requestBody)
            .retrieve()
            .bodyToMono(String.class)
            .block();
        
        return response;
    }
}
