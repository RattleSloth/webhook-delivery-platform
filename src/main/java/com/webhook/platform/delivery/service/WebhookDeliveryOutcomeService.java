package com.webhook.platform.delivery.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.webhook.platform.delivery.DeliveryAttempt;
import com.webhook.platform.delivery.WebhookDelivery;
import com.webhook.platform.delivery.repository.DeliveryAttemptRepository;
import com.webhook.platform.delivery.repository.WebhookDeliveryRepository;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;

@Service
public class WebhookDeliveryOutcomeService {

    private final WebhookDeliveryRepository webhookDeliveryRepository;
    private final DeliveryAttemptRepository deliveryAttemptRepository;

    public WebhookDeliveryOutcomeService(WebhookDeliveryRepository webhookDeliveryRepository, DeliveryAttemptRepository deliveryAttemptRepository){
        this.webhookDeliveryRepository = webhookDeliveryRepository;
        this.deliveryAttemptRepository = deliveryAttemptRepository;
    }

    @Transactional
    public void recordOutcome(
        UUID deliveryId,
        Integer responseStatus,
        String responseBody,
        String errorMessage,
        Long durationMs
    ){
        WebhookDelivery delivery = webhookDeliveryRepository
            .findById(deliveryId)
            .orElseThrow(() -> new EntityNotFoundException(
                "Webhook delivery not found: " + deliveryId
            ));

        int attempNumber = delivery.getAttemptCount() + 1 ; 

        boolean successful = errorMessage == null  
            && responseStatus != null
            && responseStatus >= 200
            && responseStatus < 300;

        String outcome = successful ? "SUCCESS" : "FAILURE";

        DeliveryAttempt attempt = new DeliveryAttempt(delivery, attempNumber, outcome, responseStatus, responseBody, errorMessage, durationMs);
        deliveryAttemptRepository.save(attempt);

        delivery.setAttemptCount(attempNumber);
        delivery.setLastAttemptAt(Instant.now());

        if(successful) {
            delivery.setStatus("SUCCESS");
        } else {
            delivery.setStatus("RETRY_SCHEDULED");
            delivery.setNextAttemptAt(Instant.now());
        }

        delivery.setLockedAt(null);
        delivery.setLockedBy(null);
    }
    
}
