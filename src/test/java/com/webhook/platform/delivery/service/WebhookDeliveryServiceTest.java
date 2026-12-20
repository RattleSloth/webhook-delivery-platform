package com.webhook.platform.delivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import com.webhook.platform.delivery.WebhookDelivery;
import com.webhook.platform.delivery.repository.WebhookDeliveryRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@SpringBootTest
@Transactional
@ExtendWith(SpringExtension.class)
public class WebhookDeliveryServiceTest {

    @Autowired
    private WebhookDeliveryService webhookDeliveryService;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private WebhookDeliveryRepository webhookDeliveryRepository;

    @Test
    void shouldClaimDeliveriesSuccessfully() {
        // Test logic for claiming deliveries
        List<WebhookDelivery> deliveries = webhookDeliveryService.claimDeliveries("worker-1", 1);

        assertEquals(1, deliveries.size());

        WebhookDelivery delivery = deliveries.get(0);

        assertEquals("IN_PROGRESS", delivery.getStatus());
        assertEquals("worker-1", delivery.getLockedBy());
        assertNotNull(delivery.getLockedAt());

        // Force Hibernate to write pending changes to PostgreSQL
entityManager.flush();

// Clear the persistence context so the next read comes from the database
entityManager.clear();

// Fetch the delivery again
WebhookDelivery persistedDelivery = webhookDeliveryRepository
        .findById(delivery.getId())
        .orElseThrow();

assertEquals("IN_PROGRESS", persistedDelivery.getStatus());
assertEquals("worker-1", persistedDelivery.getLockedBy());
assertNotNull(persistedDelivery.getLockedAt());
    }
    
}
