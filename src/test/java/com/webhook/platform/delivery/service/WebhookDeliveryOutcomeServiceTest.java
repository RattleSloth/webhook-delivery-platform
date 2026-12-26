
package com.webhook.platform.delivery.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import com.webhook.platform.delivery.DeliveryAttempt;
import com.webhook.platform.delivery.WebhookDelivery;
import com.webhook.platform.delivery.repository.DeliveryAttemptRepository;
import com.webhook.platform.delivery.repository.WebhookDeliveryRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@SpringBootTest
@Transactional
@ExtendWith(SpringExtension.class)
class WebhookDeliveryOutcomeServiceTest {

    @Autowired
    private WebhookDeliveryOutcomeService outcomeService;

    @Autowired
    private WebhookDeliveryService webhookDeliveryService;

    @Autowired
    private WebhookDeliveryRepository webhookDeliveryRepository;

    @Autowired
    private DeliveryAttemptRepository deliveryAttemptRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void shouldRecordSuccessfulDelivery() {

        ClaimedWebhookDelivery delivery = claimOneDelivery();
        UUID deliveryId = delivery.deliveryId();

        outcomeService.recordOutcome(
                deliveryId,
                200,
                "Webhook received",
                null,
                120L
        );

        verifyPersistedOutcome(
                deliveryId, "SUCCESS", "SUCCESS", 200, 1);
    }

    @Test
    void shouldRecordFailedDeliveryForHttpError() {

        ClaimedWebhookDelivery delivery = claimOneDelivery();
        UUID deliveryId = delivery.deliveryId();

        outcomeService.recordOutcome(
                deliveryId,
                500,
                "Internal server error",
                null,
                150L
        );

        verifyPersistedOutcome(
                deliveryId, "RETRY_SCHEDULED", "FAILURE", 500, 1);
    }

    @Test
    void shouldRecordFailedDeliveryForNetworkError() {

        ClaimedWebhookDelivery delivery = claimOneDelivery();
        UUID deliveryId = delivery.deliveryId();

        outcomeService.recordOutcome(
                deliveryId,
                null,
                null,
                "Connection refused",
                50L
        );

        verifyPersistedOutcome(
                deliveryId, "RETRY_SCHEDULED", "FAILURE", null, 1);
    }

    private ClaimedWebhookDelivery claimOneDelivery() {

        List<ClaimedWebhookDelivery> deliveries =
                webhookDeliveryService.claimDeliveries(
                        "outcome-test-worker", 1);

        assertFalse(deliveries.isEmpty(),
                "At least one eligible delivery is required for this test");

        return deliveries.get(0);
    }

    private void verifyPersistedOutcome(
            UUID deliveryId,
            String expectedDeliveryStatus,
            String expectedOutcome,
            Integer expectedResponseStatus,
            int expectedAttemptCount) {

        // Synchronize pending changes with PostgreSQL.
        entityManager.flush();

        // Detach managed entities to ensure we read from the database.
        entityManager.clear();

        WebhookDelivery persistedDelivery =
                webhookDeliveryRepository.findById(deliveryId)
                        .orElseThrow();

        assertEquals(expectedDeliveryStatus, persistedDelivery.getStatus());
        assertEquals(expectedAttemptCount, persistedDelivery.getAttemptCount());
        assertNotNull(persistedDelivery.getLastAttemptAt());

        assertNull(persistedDelivery.getLockedAt());
        assertNull(persistedDelivery.getLockedBy());

        List<DeliveryAttempt> attempts =
                deliveryAttemptRepository
                        .findByDelivery_IdOrderByAttemptNumberAsc(deliveryId);

        assertEquals(expectedAttemptCount, attempts.size());

        DeliveryAttempt attempt = attempts.get(0);

        assertEquals(expectedOutcome, attempt.getOutcome());
        assertEquals(expectedResponseStatus, attempt.getResponseStatus());
        assertNotNull(attempt.getAttemptedAt());
        assertNotNull(attempt.getDurationMs());
    }
}
