package com.webhook.platform.event.service;

import com.webhook.platform.event.WebhookEvent;

public record EventIngestionResult(
    WebhookEvent event,
    int deliveryCount,
    boolean isDuplicate
) {
}
