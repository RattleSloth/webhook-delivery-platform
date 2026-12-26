package com.webhook.platform.delivery.service;

import com.webhook.platform.delivery.client.WebhookHttpClient;
import com.webhook.platform.delivery.client.WebhookHttpResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import org.springframework.web.client.ResourceAccessException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookDeliveryWorkerTest {

    @Mock
    private WebhookDeliveryService webhookDeliveryService;

    @Mock
    private WebhookHttpClient webhookHttpClient;

    @Mock
    private WebhookDeliveryOutcomeService outcomeService;

    @InjectMocks
    private WebhookDeliveryWorker webhookDeliveryWorker;

    @Test
    void shouldProcessSuccessfulDelivery() {

        UUID deliveryId = UUID.randomUUID();

        ClaimedWebhookDelivery delivery =
                new ClaimedWebhookDelivery(
                        deliveryId,
                        "https://consumer.example.com/webhook",
                        null
                );

        when(webhookDeliveryService.claimDeliveries("worker-1", 1))
                .thenReturn(List.of(delivery));

        when(webhookHttpClient.sendWebhook(
                delivery.targetUrl(), delivery.payload()))
                .thenReturn(new WebhookHttpResponse(
                        200, "Received", 120L));

        int processedCount =
                webhookDeliveryWorker.processBatch("worker-1", 1);

        assertEquals(1, processedCount);

        verify(outcomeService).recordOutcome(
                deliveryId, 200, "Received", null, 120L);
    }

    @Test
    void shouldRecordFailedHttpResponse() {

        UUID deliveryId = UUID.randomUUID();

        ClaimedWebhookDelivery delivery =
                new ClaimedWebhookDelivery(
                        deliveryId,
                        "https://consumer.example.com/webhook",
                        null
                );

        when(webhookDeliveryService.claimDeliveries("worker-1", 1))
                .thenReturn(List.of(delivery));

        when(webhookHttpClient.sendWebhook(
                delivery.targetUrl(), delivery.payload()))
                .thenReturn(new WebhookHttpResponse(
                        500, "Internal Server Error", 150L));

        int processedCount =
                webhookDeliveryWorker.processBatch("worker-1", 1);

        assertEquals(1, processedCount);

        verify(outcomeService).recordOutcome(
                deliveryId, 500, "Internal Server Error", null, 150L);
    }

    @Test
    void shouldRecordNetworkFailure() {

        UUID deliveryId = UUID.randomUUID();

        ClaimedWebhookDelivery delivery =
                new ClaimedWebhookDelivery(
                        deliveryId,
                        "https://consumer.example.com/webhook",
                        null
                );

        when(webhookDeliveryService.claimDeliveries("worker-1", 1))
                .thenReturn(List.of(delivery));

        when(webhookHttpClient.sendWebhook(
                delivery.targetUrl(), delivery.payload()))
                .thenThrow(new ResourceAccessException("Connection refused"));

        int processedCount =
                webhookDeliveryWorker.processBatch("worker-1", 1);

        assertEquals(1, processedCount);

        verify(outcomeService).recordOutcome(
                eq(deliveryId),
                isNull(),
                isNull(),
                eq("Connection refused"),
                anyLong()
        );
    }

    @Test
    void shouldNotCallHttpClientWhenBatchIsEmpty() {

        when(webhookDeliveryService.claimDeliveries("worker-1", 10))
                .thenReturn(List.of());

        int processedCount =
                webhookDeliveryWorker.processBatch("worker-1", 10);

        assertEquals(0, processedCount);

        verifyNoInteractions(webhookHttpClient, outcomeService);
    }
}