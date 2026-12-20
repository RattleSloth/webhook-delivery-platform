package com.webhook.platform.endpoint.controller;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.webhook.platform.endpoint.WebhookEndpoint;
import com.webhook.platform.endpoint.dto.CreateWebhookEndpointRequest;
import com.webhook.platform.endpoint.dto.WebhookEndpointResponse;
import com.webhook.platform.endpoint.service.WebhookEndpointService;

import jakarta.validation.Valid;

@RestController 
@RequestMapping ("api/v1/endpoints")
public class WebhookEndpointController {
    
    private final WebhookEndpointService webhookEndpointService;

    public WebhookEndpointController(WebhookEndpointService webhookEndpointService) {
        this.webhookEndpointService = webhookEndpointService;
    }

    @PostMapping
    public ResponseEntity<WebhookEndpointResponse> createEndpoint(
        @Valid @RequestBody CreateWebhookEndpointRequest request){
            
            WebhookEndpoint endpoint = webhookEndpointService.createEndpoint(request);

            WebhookEndpointResponse response = new WebhookEndpointResponse(
                endpoint.getId(),
                endpoint.getName(),
                endpoint.getTargetUrl(), 
                endpoint.isActive()
            );   

            URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(endpoint.getId())
            .toUri();

        return ResponseEntity.created(location).body(response); 
        }

        @GetMapping("/{id}")
        public ResponseEntity<WebhookEndpointResponse> getEndpointById(@PathVariable UUID id){

            WebhookEndpoint endpoint = webhookEndpointService.getEndpointById(id);

            WebhookEndpointResponse response = new WebhookEndpointResponse(
                endpoint.getId(),
                endpoint.getName(),
                endpoint.getTargetUrl(), 
                endpoint.isActive()
            );

            return ResponseEntity.ok(response);

        }
}
