package com.webhook.platform.delivery.client;

public record WebhookHttpResponse(
        int statusCode,
        String responseBody,
        long durationMs
) {}