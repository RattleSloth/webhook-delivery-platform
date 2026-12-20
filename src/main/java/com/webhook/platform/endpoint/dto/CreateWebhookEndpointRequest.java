package com.webhook.platform.endpoint.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWebhookEndpointRequest (
 
    @NotBlank (message = "Endpoint name is required")
    @Size (max = 150, message = "Endpoint name must not exceed 150 characters")
    String name,

    @NotBlank (message = "Endpoint Target URL is required")
    @Size (max = 2048, message = "Endpoint Target URL must not exceed 2048 characters")
    String targetUrl
){}
