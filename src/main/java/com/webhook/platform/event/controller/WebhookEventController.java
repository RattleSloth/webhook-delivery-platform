package com.webhook.platform.event.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webhook.platform.event.dto.CreateWebhookEventRequest;
import com.webhook.platform.event.dto.WebhookEventResponse;
import com.webhook.platform.event.service.EventIngestionResult;
import com.webhook.platform.event.service.WebhookEventService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/events")
public class WebhookEventController {

    private final WebhookEventService webhookEventService;

    public WebhookEventController(WebhookEventService webhookEventService) {
        this.webhookEventService = webhookEventService;
    }

    @PostMapping
    public ResponseEntity<WebhookEventResponse> ingestEvent(@Valid @RequestBody CreateWebhookEventRequest request) {

        EventIngestionResult result = webhookEventService.ingestEvent(request);

        WebhookEventResponse response = new WebhookEventResponse(
            result.event().getId(),
            result.event().getEventType(),
            true,
            result.deliveryCount(),
            result.isDuplicate()
        );

        return ResponseEntity.accepted().body(response);
        
    }
}
