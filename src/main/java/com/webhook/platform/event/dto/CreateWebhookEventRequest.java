package com.webhook.platform.event.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record CreateWebhookEventRequest(

    @NotNull(message = "Producer ID is required")
    UUID producerId,

    @NotBlank(message = "Event type is required")
    @Size(max=100, message = "Event type must not exceed 100 characters")
    String eventType,

    @Size(max=255, message = "Payload must not exceed 255 characters")
    String idempotencyKey,

    @NotNull(message = "Payload is required")
    JsonNode payload
){
}