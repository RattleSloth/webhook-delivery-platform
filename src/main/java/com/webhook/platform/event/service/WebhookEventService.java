package com.webhook.platform.event.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webhook.platform.delivery.WebhookDelivery;
import com.webhook.platform.delivery.repository.WebhookDeliveryRepository;
import com.webhook.platform.event.WebhookEvent;
import com.webhook.platform.event.dto.CreateWebhookEventRequest;
import com.webhook.platform.event.repository.EventSubscriptionRepository;
import com.webhook.platform.event.repository.WebhookEventRepository;

@Service
public class WebhookEventService {
    
    private final WebhookEventRepository webhookEventRepository;
    private final WebhookDeliveryRepository webhookDeliveryRepository;
    private final EventSubscriptionRepository eventSubscriptionRepository;

    public WebhookEventService(WebhookEventRepository webhookEventRepository, WebhookDeliveryRepository webhookDeliveryRepository, EventSubscriptionRepository eventSubscriptionRepository) {
        this.webhookEventRepository = webhookEventRepository;
        this.webhookDeliveryRepository = webhookDeliveryRepository;
        this.eventSubscriptionRepository = eventSubscriptionRepository;
    }

    @Transactional
    public EventIngestionResult ingestEvent(CreateWebhookEventRequest request) {
        // Implement the logic to ingest the event and return the result

        if(request.idempotencyKey() != null){
            var existingEvent = webhookEventRepository.findByProducerIdAndIdempotencyKey(request.producerId(), request.idempotencyKey());
            
            //if duplicate exists, return the existing event and delivery count 
            if(existingEvent.isPresent()){
                WebhookEvent event = existingEvent.get();

                int existingDeliveryCount = Math.toIntExact(webhookDeliveryRepository.countByEvent_Id(event.getId()));

                return new EventIngestionResult(event, existingDeliveryCount, true);
            }
        }

        System.out.println("Producer ID: " + request.producerId());
        System.out.println("Event Type: " + request.eventType());
        System.out.println("Payload: " + request.payload());
        System.out.println("Idempotency Key: " + request.idempotencyKey());

        //Create and persist the event if not duplicate
        WebhookEvent newEvent = new WebhookEvent(request.producerId(), request.eventType(), request.payload(), request.idempotencyKey());
        WebhookEvent savedEvent = webhookEventRepository.save(newEvent);

        //Create delivery records for active endpoints
        var activeSubscriptions = eventSubscriptionRepository.findByEventType(request.eventType());

        List<WebhookDelivery> deliveries = activeSubscriptions.stream()
                .filter(subscription -> subscription.getEndpoint().isActive())
                .map(subscription -> new WebhookDelivery(savedEvent, subscription.getEndpoint()))
                .toList();

            deliveries.forEach(delivery -> 
                System.out.println("Delivery endpoint: " + delivery.getEndpoint().getName())
            );

        webhookDeliveryRepository.saveAll(deliveries);

        return new EventIngestionResult(savedEvent, deliveries.size(), false);
    }
}
