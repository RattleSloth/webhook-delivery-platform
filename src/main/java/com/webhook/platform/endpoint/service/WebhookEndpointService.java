package com.webhook.platform.endpoint.service;

import java.net.URI;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.webhook.platform.endpoint.WebhookEndpoint;
import com.webhook.platform.endpoint.dto.CreateWebhookEndpointRequest;
import com.webhook.platform.endpoint.repository.WebhookEndpointRepository;

import jakarta.persistence.EntityNotFoundException;

@Service 
public class WebhookEndpointService {

    private final WebhookEndpointRepository webhookEndpointRepository;

    WebhookEndpointService(WebhookEndpointRepository webhookEndpointRepository) {
        this.webhookEndpointRepository = webhookEndpointRepository;
    }

    public WebhookEndpoint getEndpointById(UUID enpointId){
        return webhookEndpointRepository.findById(enpointId)
        .orElseThrow(() -> 
        new EntityNotFoundException("Webhook endpoint not found: " + enpointId));
    }

    public WebhookEndpoint createEndpoint(CreateWebhookEndpointRequest request) {

        URI targetUri = URI.create(request.targetUrl());

        if(targetUri.getHost() == null ||
            (!"http".equalsIgnoreCase(targetUri.getScheme()) && !"https".equalsIgnoreCase(targetUri.getScheme()))
        ){
            throw new IllegalArgumentException("Invalid target URL: " + request.targetUrl());
        }

        WebhookEndpoint webhookEndpoint = new WebhookEndpoint(request.name(), request.targetUrl());

        return webhookEndpointRepository.save(webhookEndpoint);
    }
    
}
