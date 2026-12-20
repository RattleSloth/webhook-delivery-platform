package com.webhook.platform.delivery.repository;

import com.webhook.platform.delivery.WebhookDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface WebhookDeliveryRepository
        extends JpaRepository<WebhookDelivery, UUID> {

        long countByEvent_Id(UUID eventId);

        @Query(value="""
                SELECT *
                FROM webhook_deliveries
                WHERE status in ('PENDING', 'RETRY_SCHEDULED')
                AND next_attempt_at <= CURRENT_TIMESTAMP
                ORDER BY created_at, id
                LIMIT :batchSize
                FOR UPDATE SKIP LOCKED
                """, nativeQuery = true)
        List<WebhookDelivery> findDeliveriesToClaim(@Param("batchSize") int batchSize);
}