package com.webhook.platform.delivery.retry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.webhook.platform.retry.RetryPolicy;

public class RetryPolicyTest {

    private final RetryPolicy retryPolicy = new RetryPolicy();

    @Test
    void shouldAllowRetryBeforeMaximumAttempts() {

        assertTrue(retryPolicy.shouldRetry(1));
        assertTrue(retryPolicy.shouldRetry(2));
        assertTrue(retryPolicy.shouldRetry(4));
    }

    @Test
    void shouldNotAllowRetryAfterMaximumAttempts() {

        assertFalse(retryPolicy.shouldRetry(5));
        assertFalse(retryPolicy.shouldRetry(6));
    }

    @Test
    void shouldCalculateExponentialBackoffCorrectly() {

        Instant currentTime =
                Instant.parse("2026-12-27T10:00:00Z");

        assertEquals(
                currentTime.plusSeconds(10),
                retryPolicy.calculateNextAttemptAt(1, currentTime));

        assertEquals(
                currentTime.plusSeconds(20),
                retryPolicy.calculateNextAttemptAt(2, currentTime));

        assertEquals(
                currentTime.plusSeconds(40),
                retryPolicy.calculateNextAttemptAt(3, currentTime));

        assertEquals(
                currentTime.plusSeconds(80),
                retryPolicy.calculateNextAttemptAt(4, currentTime));
    }

    @Test
    void shouldRespectMaximumRetryDelay() {

        Instant currentTime =
                Instant.parse("2026-12-27T10:00:00Z");

        assertEquals(
                currentTime.plusSeconds(900),
                retryPolicy.calculateNextAttemptAt(10, currentTime));
    }
       
}
