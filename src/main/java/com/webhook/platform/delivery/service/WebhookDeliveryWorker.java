package com.webhook.platform.delivery.service;

import java.util.List;

import org.springframework.web.client.RestClientException;

import com.webhook.platform.delivery.client.WebhookHttpClient;
import com.webhook.platform.delivery.client.WebhookHttpResponse;

public class WebhookDeliveryWorker {

    private final WebhookDeliveryService webhookDeliveryService;
    private final WebhookHttpClient webhookHttpClient;
    private final WebhookDeliveryOutcomeService webhookDeliveryOutcomeService;

    public WebhookDeliveryWorker(WebhookDeliveryService webhookDeliveryService, WebhookHttpClient webhookHttpClient, WebhookDeliveryOutcomeService webhookDeliveryOutcomeService){
        this.webhookDeliveryService = webhookDeliveryService;
        this.webhookHttpClient = webhookHttpClient;
        this.webhookDeliveryOutcomeService = webhookDeliveryOutcomeService;
    }
    
    //Think of this class as the orchestrator. It doesn't implement database claiming, 
    // HTTP communication, or outcome persistence itself. 
    // It coordinates the three services that already handle those responsibilities.
    public int processBatch(String workerId, int batchSize){

        List<ClaimedWebhookDelivery> deliveries = webhookDeliveryService.claimDeliveries(workerId, batchSize);

        for(ClaimedWebhookDelivery delivery : deliveries){

            long startTime = System.nanoTime();

            try{

               WebhookHttpResponse response =  webhookHttpClient.sendWebhook(delivery.targetUrl(), delivery.payload());

               webhookDeliveryOutcomeService.recordOutcome(delivery.deliveryId(), response.statusCode(), response.responseBody(), null, response.durationMs());
            }catch(RestClientException | IllegalArgumentException ex){

                long durationMs = (System.nanoTime() - startTime) / 1_000_000;

                webhookDeliveryOutcomeService.recordOutcome(delivery.deliveryId(), null, null
                            , ex.getMessage() == null 
                            ? ex.getClass().getSimpleName()
                            : ex.getMessage(),
                            durationMs);

            }
        }

        return deliveries.size();
    }
}
