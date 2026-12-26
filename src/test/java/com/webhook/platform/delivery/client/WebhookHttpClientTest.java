package com.webhook.platform.delivery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public class WebhookHttpClientTest {
    
    private HttpServer server;
    private WebhookHttpClient webhookHttpClient;
    private WebhookDestinationValidator destinationValidator;

    private final AtomicInteger responseStatus =  new AtomicInteger(200);
    private final AtomicReference<String> responseBody =  new AtomicReference<>("Webhook received");
    private final AtomicReference<String> receivedRequestBody = new AtomicReference<String>();

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @BeforeEach
    void setUp() throws IOException{

        server = server.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/webhook", exchange -> {
            receivedRequestBody.set(
                new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
                )
            );

            byte[] response = responseBody.get().getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(responseStatus.get(), response.length);

            exchange.getResponseBody().write(response);
            exchange.close();
        });

        server.start();

        destinationValidator = mock(WebhookDestinationValidator.class);

        URI localUri = URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/webhook");

        when(destinationValidator.validate(anyString())).thenReturn(localUri);

        webhookHttpClient = new WebhookHttpClient(destinationValidator);
    }

    @AfterEach
    void tearDown(){
        if(server != null){
            server.stop(0);
        }
    }

    @Test
    void shouldSendWebhookSuccessfully() throws Exception {

        JsonNode payload = jsonMapper.readTree("""
                {
                    "orderId": "ORD-101",
                    "status": "PLACED"
                }
                """);

        WebhookHttpResponse response =
                webhookHttpClient.sendWebhook(
                        "https://consumer.example.com/webhook",
                        payload);

        assertEquals(200, response.statusCode());
        assertEquals("Webhook received", response.responseBody());
        assertTrue(response.durationMs() >= 0);

        assertNotNull(receivedRequestBody.get());
        assertTrue(receivedRequestBody.get().contains("ORD-101"));
        assertTrue(receivedRequestBody.get().contains("PLACED"));
    }

    @Test
    void shouldCaptureClientErrorResponse() throws Exception {

        responseStatus.set(400);
        responseBody.set("Invalid event payload");

        JsonNode payload = jsonMapper.readTree("""
                {
                    "orderId": "ORD-102"
                }
                """);

        WebhookHttpResponse response =
                webhookHttpClient.sendWebhook(
                        "https://consumer.example.com/webhook",
                        payload);

        assertEquals(400, response.statusCode());
        assertEquals("Invalid event payload", response.responseBody());
    }

    @Test
    void shouldCaptureServerErrorResponse() throws Exception {

        responseStatus.set(500);
        responseBody.set("Internal server error");

        JsonNode payload = jsonMapper.readTree("""
                {
                    "orderId": "ORD-103"
                }
                """);

        WebhookHttpResponse response =
                webhookHttpClient.sendWebhook(
                        "https://consumer.example.com/webhook",
                        payload);

        assertEquals(500, response.statusCode());
        assertEquals("Internal server error", response.responseBody());
    }

    @Test
void shouldThrowExceptionWhenConsumerIsUnavailable() throws Exception {

    JsonNode payload = jsonMapper.readTree("""
            {
                "orderId": "ORD-104"
            }
            """);

    // Stop the local server to simulate an unavailable consumer.
    server.stop(0);

    assertThrows(
            ResourceAccessException.class,
            () -> webhookHttpClient.sendWebhook(
                    "https://consumer.example.com/webhook",
                    payload)
    );
}
}
