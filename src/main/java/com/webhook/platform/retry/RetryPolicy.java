package com.webhook.platform.retry;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Component;

@Component
public class RetryPolicy {

    private static final int MAX_ATTEMPTS = 5;
    private static final long INITIAL_DELAY_SECONDS = 10;
    private static final long MAX_DELAY_SECONDS = 900;

    public boolean shouldRetry(int attemptNumber){
        return attemptNumber < MAX_ATTEMPTS;
    }

    public Instant calculateNextAttemptAt(int attemptNumber, Instant currentTime){
        long delaySeconds = INITIAL_DELAY_SECONDS;

        for(int i=1 ; i<attemptNumber ; i++){
            delaySeconds = Math.min(
                delaySeconds * 2, MAX_DELAY_SECONDS);
        }

        return currentTime.plus(Duration.ofSeconds(delaySeconds));
    }
}
