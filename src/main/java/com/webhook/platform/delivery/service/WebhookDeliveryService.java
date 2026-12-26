package com.webhook.platform.delivery.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webhook.platform.delivery.WebhookDelivery;
import com.webhook.platform.delivery.repository.WebhookDeliveryRepository;

@Service
public class WebhookDeliveryService {

    private final WebhookDeliveryRepository webhookDeliveryRepository;

    public WebhookDeliveryService(WebhookDeliveryRepository webhookDeliveryRepository) {
        this.webhookDeliveryRepository = webhookDeliveryRepository;
    }

    @Transactional
    public List<ClaimedWebhookDelivery> claimDeliveries(String workerId, int batchSize){

        if(workerId == null || workerId.isBlank()){
            throw new IllegalArgumentException("Worker ID cannot be null or empty");
        }

        if(batchSize <= 0){
            throw new IllegalArgumentException("Batch size must be greater than zero");
        }

        List<WebhookDelivery> deliveries = webhookDeliveryRepository.findDeliveriesToClaim(batchSize);
        
        for(WebhookDelivery delivery : deliveries){
            delivery.setStatus("IN_PROGRESS");
            delivery.setLockedAt(Instant.now());
            delivery.setLockedBy(workerId);
        }

        return deliveries.stream()
            .map(delivery -> new ClaimedWebhookDelivery(
                delivery.getId(),
                delivery.getEndpoint().getTargetUrl(),
                delivery.getEvent().getPayload()
            ))
            .toList();
    }
}
