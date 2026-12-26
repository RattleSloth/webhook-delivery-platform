package com.webhook.platform.delivery.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

public class WebhookDestinationValidatorTest {
    
    private final WebhookDestinationValidator validator = new WebhookDestinationValidator();

    @Test
    void shouldAcceptPublicIpAddress(){
        assertDoesNotThrow(() -> validator.validate("http://8.8.8.8/webhook"));
    }

    @Test
    void shouldRejectLoopbackAddress(){
        assertThrows(IllegalArgumentException.class, () -> validator.validate("http://127.0.0.1:8080/admin"));
    }

    @Test
    void shouldRejectPrivateIpAddress(){
        assertThrows(IllegalArgumentException.class, () -> validator.validate("http://192.168.1.10/webhook"));
    }

    @Test
    void shouldRejectLinkLocalAddress() {

        assertThrows(IllegalArgumentException.class, () ->
                validator.validate("http://169.254.169.254/metadata"));
    }

    @Test
    void shouldRejectUnsupportedScheme() {

        assertThrows(IllegalArgumentException.class, () ->
                validator.validate("ftp://8.8.8.8/webhook"));
    }

    @Test
    void shouldRejectLocalhost() {

        assertThrows(IllegalArgumentException.class, () ->
                validator.validate("http://localhost:8080/admin"));
    }
}
