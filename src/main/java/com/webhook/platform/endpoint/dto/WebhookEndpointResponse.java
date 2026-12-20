package com.webhook.platform.endpoint.dto;

import java.util.UUID;

public record WebhookEndpointResponse (
     UUID id,
     String name,
     String targetUrl,
     boolean active
){
}
