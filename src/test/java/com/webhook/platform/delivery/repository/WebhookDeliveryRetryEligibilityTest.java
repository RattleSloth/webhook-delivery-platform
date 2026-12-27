package com.webhook.platform.delivery.repository;

import com.webhook.platform.delivery.WebhookDelivery;
import com.webhook.platform.endpoint.WebhookEndpoint;
import com.webhook.platform.endpoint.repository.WebhookEndpointRepository;
import com.webhook.platform.event.WebhookEvent;
import com.webhook.platform.event.repository.WebhookEventRepository;

import tools.jackson.databind.json.JsonMapper;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class WebhookDeliveryRetryEligibilityTest {

    @Autowired
    private WebhookDeliveryRepository deliveryRepository;

    @Autowired
    private WebhookEndpointRepository endpointRepository;

    @Autowired
    private WebhookEventRepository eventRepository;

    @Autowired
    private EntityManager entityManager;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void shouldNotClaimDeliveryBeforeNextAttemptTime() {

        WebhookDelivery delivery = createTestDelivery();

        delivery.setStatus("RETRY_SCHEDULED");
        delivery.setNextAttemptAt(Instant.now().plusSeconds(60));

        entityManager.flush();

        var claimed = deliveryRepository.findDeliveriesToClaim(10);

        assertFalse(
                claimed.stream().anyMatch(
                        item -> item.getId().equals(delivery.getId())),
                "Delivery must not be claimed before its scheduled retry time"
        );
    }

    @Test
    void shouldNotClaimDeadDelivery() {

        WebhookDelivery delivery = createTestDelivery();

        delivery.setStatus("DEAD");
        delivery.setNextAttemptAt(Instant.now().minusSeconds(60));

        entityManager.flush();

        var claimed = deliveryRepository.findDeliveriesToClaim(10);

        assertFalse(
                claimed.stream().anyMatch(
                        item -> item.getId().equals(delivery.getId())),
                "Dead deliveries must never be automatically claimed"
        );
    }

    private WebhookDelivery createTestDelivery() {

        WebhookEndpoint endpoint = endpointRepository.save(
                new WebhookEndpoint(
                        "Retry Eligibility Test",
                        "https://consumer.example.com/webhook"
                )
        );

        WebhookEvent event = eventRepository.save(
                new WebhookEvent(
                        UUID.randomUUID(),
                        "ORDER_PLACED",
                        jsonMapper.createObjectNode(),
                        UUID.randomUUID().toString()
                )
        );

        return deliveryRepository.save(
                new WebhookDelivery(event, endpoint)
        );
    }
}