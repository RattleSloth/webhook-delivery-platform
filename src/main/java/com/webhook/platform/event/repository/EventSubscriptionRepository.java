package com.webhook.platform.event.repository;

import com.webhook.platform.event.EventSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EventSubscriptionRepository
        extends JpaRepository<EventSubscription, UUID> {

    List<EventSubscription> findByEventType(String eventType);

    boolean existsByEndpoint_IdAndEventType(UUID endpointId, String eventType);
}