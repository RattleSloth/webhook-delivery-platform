package com.webhook.platform.delivery.service;

import com.webhook.platform.delivery.DeliveryAttempt;
import com.webhook.platform.delivery.WebhookDelivery;
import com.webhook.platform.delivery.repository.DeliveryAttemptRepository;
import com.webhook.platform.delivery.repository.WebhookDeliveryRepository;
import com.webhook.platform.endpoint.WebhookEndpoint;
import com.webhook.platform.endpoint.repository.WebhookEndpointRepository;
import com.webhook.platform.event.WebhookEvent;
import com.webhook.platform.event.repository.WebhookEventRepository;

import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class WebhookDeliveryRetryTest {

    @Autowired
    private WebhookDeliveryOutcomeService outcomeService;

    @Autowired
    private WebhookEndpointRepository endpointRepository;

    @Autowired
    private WebhookEventRepository eventRepository;

    @Autowired
    private WebhookDeliveryRepository deliveryRepository;

    @Autowired
    private DeliveryAttemptRepository attemptRepository;

    @Autowired
    private EntityManager entityManager;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void shouldScheduleRetryAfterFirstFailure() {

        WebhookDelivery delivery = createTestDelivery();

        outcomeService.recordOutcome(
                delivery.getId(),
                500,
                "Internal Server Error",
                null,
                100L
        );

        entityManager.flush();
        entityManager.clear();

        WebhookDelivery updated = findDelivery(delivery.getId());

        assertEquals("RETRY_SCHEDULED", updated.getStatus());
        assertEquals(1, updated.getAttemptCount());
        assertNotNull(updated.getNextAttemptAt());
        assertNotNull(updated.getLastAttemptAt());

        List<DeliveryAttempt> attempts =
                attemptRepository.findByDelivery_IdOrderByAttemptNumberAsc(
                        delivery.getId());

        assertEquals(1, attempts.size());
        assertEquals("FAILURE", attempts.get(0).getOutcome());
    }

    @Test
    void shouldMarkDeliveryDeadAfterMaximumAttempts() {

        WebhookDelivery delivery = createTestDelivery();

        for (int attempt = 1; attempt <= 5; attempt++) {

            outcomeService.recordOutcome(
                    delivery.getId(),
                    500,
                    "Internal Server Error",
                    null,
                    100L
            );
        }

        entityManager.flush();
        entityManager.clear();

        WebhookDelivery updated = findDelivery(delivery.getId());

        assertEquals("DEAD", updated.getStatus());
        assertEquals(5, updated.getAttemptCount());

        List<DeliveryAttempt> attempts =
                attemptRepository.findByDelivery_IdOrderByAttemptNumberAsc(
                        delivery.getId());

        assertEquals(5, attempts.size());

        for (int i = 0; i < attempts.size(); i++) {
            assertEquals(i + 1, attempts.get(i).getAttemptNumber());
            assertEquals("FAILURE", attempts.get(i).getOutcome());
        }
    }

    @Test
    void shouldMarkDeliverySuccessful() {

        WebhookDelivery delivery = createTestDelivery();

        outcomeService.recordOutcome(
                delivery.getId(),
                200,
                "Webhook received",
                null,
                120L
        );

        entityManager.flush();
        entityManager.clear();

        WebhookDelivery updated = findDelivery(delivery.getId());

        assertEquals("SUCCESS", updated.getStatus());
        assertEquals(1, updated.getAttemptCount());

        List<DeliveryAttempt> attempts =
                attemptRepository.findByDelivery_IdOrderByAttemptNumberAsc(
                        delivery.getId());

        assertEquals(1, attempts.size());
        assertEquals("SUCCESS", attempts.get(0).getOutcome());
    }

    private WebhookDelivery createTestDelivery() {

        WebhookEndpoint endpoint = new WebhookEndpoint(
                "Retry Test Endpoint",
                "https://consumer.example.com/webhook"
        );

        endpoint = endpointRepository.save(endpoint);

        WebhookEvent event = new WebhookEvent(
                UUID.randomUUID(),
                "ORDER_PLACED",
                jsonMapper.createObjectNode(),
                UUID.randomUUID().toString()
        );

        event = eventRepository.save(event);

        WebhookDelivery delivery =
                new WebhookDelivery(event, endpoint);

        return deliveryRepository.save(delivery);
    }

    private WebhookDelivery findDelivery(UUID deliveryId) {

        return deliveryRepository.findById(deliveryId)
                .orElseThrow();
    }
}