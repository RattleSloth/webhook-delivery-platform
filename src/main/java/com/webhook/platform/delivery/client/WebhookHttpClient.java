package com.webhook.platform.delivery.client;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;

@Component
public class WebhookHttpClient {

    private final RestClient restClient;
    private final WebhookDestinationValidator webhookDestinationValidator;

    public WebhookHttpClient(WebhookDestinationValidator webhookDestinationValidator) {

        this.webhookDestinationValidator = webhookDestinationValidator;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient=RestClient.builder().requestFactory(requestFactory).build();
    }

    public WebhookHttpResponse sendWebhook(String targetUrl, JsonNode payload) {

        var validatedUri = webhookDestinationValidator.validate(targetUrl);

        long startTime = System.nanoTime();

        return restClient.post()
                .uri(validatedUri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .exchange((request,response) -> {
                    String responseBody = new String(
                        response.getBody().readAllBytes(),
                        StandardCharsets.UTF_8
                    );

                    long durationMs = (System.nanoTime() - startTime) / 1_000_000;

                    return new WebhookHttpResponse(
                        response.getStatusCode().value(),
                        responseBody,
                        durationMs
                );
                });

            }

    }
