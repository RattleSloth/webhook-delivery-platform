package com.webhook.platform.event.service;

import org.springframework.stereotype.Service;

import com.webhook.platform.endpoint.service.WebhookEndpointService;
import com.webhook.platform.event.EventSubscription;
import com.webhook.platform.event.dto.CreateEventSubscriptionRequest;
import com.webhook.platform.event.repository.EventSubscriptionRepository;

@Service
public class EventSubscriptionService {
    
    private final EventSubscriptionRepository eventSubscriptionRepository;
    private final WebhookEndpointService webhookEndpointService;

    public EventSubscriptionService(EventSubscriptionRepository eventSubscriptionRepository, WebhookEndpointService webhookEndpointService) {
        this.eventSubscriptionRepository = eventSubscriptionRepository;
        this.webhookEndpointService = webhookEndpointService;
    }

    public EventSubscription createEventSubscription(CreateEventSubscriptionRequest request){

        var endpoint = webhookEndpointService.getEndpointById(request.endpointId());

        boolean alreadySubscribed = eventSubscriptionRepository.existsByEndpoint_IdAndEventType(endpoint.getId(), request.eventType());

        if (alreadySubscribed) {
            throw new IllegalArgumentException("Already subscribed to this event type for the given endpoint");
        }

        EventSubscription eventSubscription = new EventSubscription(
            endpoint, request.eventType());

        return eventSubscriptionRepository.save(eventSubscription);
    }
}
