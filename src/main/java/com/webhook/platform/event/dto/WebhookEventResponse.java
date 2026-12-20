package com.webhook.platform.event.dto;

import java.util.UUID;

public record WebhookEventResponse(

    UUID id,
    String eventType,
    boolean accepted,
    int deliveryCount,
    boolean duplicate
) {
}
