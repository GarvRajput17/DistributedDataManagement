package com.example.orderservice.service;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.orderservice.domain.Order;
import com.example.orderservice.domain.ProcessStatus;
import com.example.orderservice.repo.OrderDatabase;

@Service
public class OrderRecoveryService {
    private final OrderDatabase orderDatabase;
    private final CompensationService compensationService;
    private final OutboxService outboxService;
    private final long pendingTimeoutSeconds;
    private final long paymentPendingTimeoutSeconds;

    public OrderRecoveryService(OrderDatabase orderDatabase,
                                CompensationService compensationService,
                                OutboxService outboxService,
                                @Value("${order.recovery.pending-timeout-seconds:180}") long pendingTimeoutSeconds,
                                @Value("${order.recovery.payment-pending-timeout-seconds:120}") long paymentPendingTimeoutSeconds) {
        this.orderDatabase = orderDatabase;
        this.compensationService = compensationService;
        this.outboxService = outboxService;
        this.pendingTimeoutSeconds = pendingTimeoutSeconds;
        this.paymentPendingTimeoutSeconds = paymentPendingTimeoutSeconds;
    }

    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void recoverStuckOrders() {
        recoverByStatus(ProcessStatus.PENDING, pendingTimeoutSeconds, "recovery timeout in PENDING");
        recoverByStatus(ProcessStatus.PAYMENT_PENDING, paymentPendingTimeoutSeconds, "recovery timeout in PAYMENT_PENDING");
    }

    private void recoverByStatus(ProcessStatus status, long timeoutSeconds, String reason) {
        Instant cutoff = Instant.now().minusSeconds(timeoutSeconds);
        List<Order> stuckOrders = orderDatabase.findTop100ByProcessStatusAndCreatedAtBeforeOrderByCreatedAtAsc(status, cutoff);
        for (Order order : stuckOrders) {
            compensationService.enqueueRecoveryCompensationsIfMissing(order);
            compensationService.processPendingForOrder(order.getId());
            order.markCancelled();
            order.markAsCancelled();
            order.markAsOrderCancelled();
            orderDatabase.save(order);
            outboxService.enqueueOrderEvent(order.getId(), "ORDER_CANCELLED", reason);
        }
    }
}

