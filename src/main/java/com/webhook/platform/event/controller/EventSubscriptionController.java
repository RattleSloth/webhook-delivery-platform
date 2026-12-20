package com.webhook.platform.event.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.webhook.platform.event.EventSubscription;
import com.webhook.platform.event.dto.CreateEventSubscriptionRequest;
import com.webhook.platform.event.dto.EventSubscriptionResponse;
import com.webhook.platform.event.service.EventSubscriptionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("api/v1/subscriptions")
public class EventSubscriptionController {

    private final EventSubscriptionService eventSubscriptionService;

    public EventSubscriptionController(EventSubscriptionService eventSubscriptionService) {
        this.eventSubscriptionService = eventSubscriptionService;
    }

    @PostMapping
    public ResponseEntity<EventSubscriptionResponse> createEventSubscription(@Valid @RequestBody CreateEventSubscriptionRequest request) {
        // Implementation for creating an event subscription

        EventSubscription response = eventSubscriptionService.createEventSubscription(request);

        EventSubscriptionResponse eventSubscriptionResponse = new EventSubscriptionResponse(
            response.getId(),
            response.getEndpoint().getId(),
            response.getEventType()
        );

        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(response.getId())
            .toUri();
            
        return ResponseEntity.created(location).body(eventSubscriptionResponse);
    }
    
}
