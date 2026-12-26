package com.webhook.platform.delivery.repository;

import com.webhook.platform.delivery.DeliveryAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DeliveryAttemptRepository
        extends JpaRepository<DeliveryAttempt, UUID> {

        List<DeliveryAttempt> findByDelivery_IdOrderByAttemptNumberAsc(
        UUID deliveryId);
}