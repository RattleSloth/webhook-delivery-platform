package com.webhook.platform.endpoint.repository;

import com.webhook.platform.endpoint.WebhookEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WebhookEndpointRepository
        extends JpaRepository<WebhookEndpoint, UUID> {
}