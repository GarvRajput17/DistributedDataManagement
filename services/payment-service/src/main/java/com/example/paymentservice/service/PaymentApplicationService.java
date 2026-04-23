package com.example.paymentservice.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.paymentservice.api.ChargeResponse;
import com.example.paymentservice.domain.PaymentStatus;
import com.example.paymentservice.domain.PaymentTransaction;
import com.example.paymentservice.repo.PaymentTransactionDatabase;

@Service
public class PaymentApplicationService {

    private final PaymentTransactionDatabase paymentTransactionDatabase;
    private final PaymentOutboxService outboxService;

    public PaymentApplicationService(PaymentTransactionDatabase paymentTransactionDatabase,
                                     PaymentOutboxService outboxService) {
        this.paymentTransactionDatabase = paymentTransactionDatabase;
        this.outboxService = outboxService;
    }

    @Transactional
    public ChargeResponse charge(Long orderId, BigDecimal amount, String idempotencyKey) {
        PaymentTransaction existing = paymentTransactionDatabase.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null && "CHARGE".equals(existing.getOperationType())) {
            boolean success = existing.getStatus() == PaymentStatus.SUCCESS;
            return success ? new ChargeResponse(true, "Payment successful (idempotent replay)")
                    : new ChargeResponse(false, "Payment failed (idempotent replay)");
        }

        // Simple deterministic rule to simulate occasional failures.
        boolean success = amount.compareTo(new BigDecimal("200000")) < 0;
        PaymentStatus status = success ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;

        paymentTransactionDatabase.save(new PaymentTransaction(
                orderId, amount, status, success ? "SIM-OK" : "SIM-FAILED", "CHARGE", idempotencyKey));
        outboxService.enqueuePaymentEvent(orderId, success ? "PAYMENT_CHARGED" : "PAYMENT_FAILED",
                "charge attempted amount=" + amount);

        return success ? new ChargeResponse(true, "Payment successful")
                : new ChargeResponse(false, "Payment failed");
    }

    @Transactional
    public void refund(Long orderId, String idempotencyKey) {
        PaymentTransaction existing = paymentTransactionDatabase.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null && "REFUND".equals(existing.getOperationType())) {
            return;
        }
        paymentTransactionDatabase.save(new PaymentTransaction(
                orderId, BigDecimal.ZERO, PaymentStatus.SUCCESS, "SIM-REFUND", "REFUND", idempotencyKey));
        outboxService.enqueuePaymentEvent(orderId, "PAYMENT_REFUNDED", "refund applied");
    }
}

