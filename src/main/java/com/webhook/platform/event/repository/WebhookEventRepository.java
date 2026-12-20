package com.webhook.platform.event.repository;

import com.webhook.platform.event.WebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WebhookEventRepository
        extends JpaRepository<WebhookEvent, UUID> {

        Optional<WebhookEvent> findByProducerIdAndIdempotencyKey(UUID producerId, String idempotencyKey);
}