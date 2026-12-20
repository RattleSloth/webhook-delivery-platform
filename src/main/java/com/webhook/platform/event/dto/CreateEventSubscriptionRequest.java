package com.webhook.platform.event.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateEventSubscriptionRequest(

    @NotNull(message = "Endpoint ID is required")
    UUID endpointId,

    @NotBlank(message = "Event type is required")
    @Size(max=100, message = "Event type must not exceed 100 characters")
    String eventType
){}