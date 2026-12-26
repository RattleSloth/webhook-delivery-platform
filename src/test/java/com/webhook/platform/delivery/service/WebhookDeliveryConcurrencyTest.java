package com.webhook.platform.delivery.service;

import com.webhook.platform.delivery.WebhookDelivery;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class WebhookDeliveryConcurrencyTest {

    @Autowired
    private WebhookDeliveryService webhookDeliveryService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void twoWorkersShouldNotClaimTheSameDelivery() throws Exception {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        CountDownLatch firstWorkerClaimed = new CountDownLatch(1);
        CountDownLatch releaseFirstWorker = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        List<ClaimedWebhookDelivery> firstClaim = null;
        List<ClaimedWebhookDelivery> secondClaim = null;

        try {
            Future<List<ClaimedWebhookDelivery>> firstWorker = executor.submit(() ->
                    transactionTemplate.execute(status -> {
                        List<ClaimedWebhookDelivery> deliveries =
                                webhookDeliveryService.claimDeliveries(
                                        "concurrency-worker-1", 1);

                        firstWorkerClaimed.countDown();

                    try {
                            if (!releaseFirstWorker.await(10, TimeUnit.SECONDS)) {
                                throw new IllegalStateException(
                                        "Timed out waiting to release first worker");
                            }
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException(ex);
                        }

                        return deliveries;
                    }));

            assertTrue(firstWorkerClaimed.await(10, TimeUnit.SECONDS));

            Future<List<ClaimedWebhookDelivery>> secondWorker = executor.submit(() ->
                    transactionTemplate.execute(status ->
                            webhookDeliveryService.claimDeliveries(
                                    "concurrency-worker-2", 1)));

            secondClaim = secondWorker.get(10, TimeUnit.SECONDS);

            releaseFirstWorker.countDown();

            firstClaim = firstWorker.get(10, TimeUnit.SECONDS);

            assertEquals(1, firstClaim.size());
            assertEquals(1, secondClaim.size());

            assertNotEquals(
                    firstClaim.get(0).deliveryId(),
                    secondClaim.get(0).deliveryId(),
                    "Both workers must claim different deliveries"
            );

        } finally {
            releaseFirstWorker.countDown();
            executor.shutdownNow();

            // Restore the deliveries used by this test.
            jdbcTemplate.update("""
                    UPDATE webhook_deliveries
                    SET status = 'PENDING',
                        locked_at = NULL,
                        locked_by = NULL,
                        updated_at = CURRENT_TIMESTAMP
                    WHERE locked_by IN (
                        'concurrency-worker-1',
                        'concurrency-worker-2'
                    )
                    """);
        }
    }
}       