package com.webhook.platform.delivery.service;

import java.util.UUID;

import tools.jackson.databind.JsonNode;

public record ClaimedWebhookDelivery(
        UUID deliveryId,
        String targetUrl,
        JsonNode payload
) {}