package com.example.paymentservice.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.paymentservice.api.ChargeResponse;
import com.example.paymentservice.domain.BankAccount;
import com.example.paymentservice.domain.PaymentStatus;
import com.example.paymentservice.domain.PaymentTransaction;
import com.example.paymentservice.repo.BankAccountDatabase;
import com.example.paymentservice.repo.PaymentTransactionDatabase;

@Service
public class PaymentApplicationService {

    private final PaymentTransactionDatabase paymentTransactionDatabase;
    private final BankAccountDatabase bankAccountDatabase;
    private final PaymentOutboxService outboxService;

    public PaymentApplicationService(PaymentTransactionDatabase paymentTransactionDatabase,
                                     BankAccountDatabase bankAccountDatabase,
                                     PaymentOutboxService outboxService) {
        this.paymentTransactionDatabase = paymentTransactionDatabase;
        this.bankAccountDatabase = bankAccountDatabase;
        this.outboxService = outboxService;
    }

    @Transactional
    public ChargeResponse charge(Long orderId, BigDecimal amount, Long customerId, String idempotencyKey) {
        PaymentTransaction existing = paymentTransactionDatabase.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null && "CHARGE".equals(existing.getOperationType())) {
            boolean success = existing.getStatus() == PaymentStatus.SUCCESS;
            return success ? new ChargeResponse(true, "Payment successful (idempotent replay)")
                    : new ChargeResponse(false, "Payment failed (idempotent replay)");
        }

        boolean success = false;
        BankAccount account = bankAccountDatabase.findById(customerId).orElse(null);
        if (account != null) {
            try {
                account.debit(amount);
                bankAccountDatabase.save(account);
                success = true;
            } catch (IllegalArgumentException e) {
                success = false;
            }
        }

        PaymentStatus status = success ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;

        paymentTransactionDatabase.save(new PaymentTransaction(
                orderId, amount, status, success ? "REAL-OK" : "REAL-FAILED", "CHARGE", idempotencyKey));
        
        String eventPayload = success ? 
            String.format("{\"customerId\":%d, \"amount\":%s}", customerId, amount.toString()) :
            String.format("{\"customerId\":%d, \"amount\":%s, \"reason\":\"Insufficient funds\"}", customerId, amount.toString());
            
        outboxService.enqueuePaymentEvent(orderId, success ? "PAYMENT_CHARGED" : "PAYMENT_FAILED", eventPayload);

        return success ? new ChargeResponse(true, "Payment successful")
                : new ChargeResponse(false, "Payment failed: Insufficient funds or invalid account");
    }

    @Transactional
    public void refund(Long orderId, Long customerId, String idempotencyKey) {
        PaymentTransaction existing = paymentTransactionDatabase.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null && "REFUND".equals(existing.getOperationType())) {
            return;
        }
        
        BigDecimal amountToRefund = BigDecimal.ZERO;
        PaymentTransaction originalCharge = paymentTransactionDatabase.findAll()
                .stream()
                .filter(t -> t.getOrderId().equals(orderId) && "CHARGE".equals(t.getOperationType()) && t.getStatus() == PaymentStatus.SUCCESS)
                .findFirst()
                .orElse(null);
                
        if (originalCharge != null) {
            amountToRefund = originalCharge.getAmount();
            BankAccount account = bankAccountDatabase.findById(customerId).orElse(null);
            if (account != null) {
                account.credit(amountToRefund);
                bankAccountDatabase.save(account);
            }
        }

        paymentTransactionDatabase.save(new PaymentTransaction(
                orderId, amountToRefund, PaymentStatus.SUCCESS, "REAL-REFUND", "REFUND", idempotencyKey));
        outboxService.enqueuePaymentEvent(orderId, "PAYMENT_REFUNDED", "refund applied");
    }
}
