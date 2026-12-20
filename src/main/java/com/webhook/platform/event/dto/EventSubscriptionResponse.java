package com.webhook.platform.event.dto;

import java.util.UUID;

public record EventSubscriptionResponse (
    UUID id,
    UUID endpointId,
    String eventType
){
}
