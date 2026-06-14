package com.example.paymentservice.api;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;

import com.example.paymentservice.service.PaymentApplicationService;

@RestController
@RequestMapping("/internal/payments")
public class PaymentInternalController {

    private final PaymentApplicationService paymentService;

    public PaymentInternalController(PaymentApplicationService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/charge")
    public ChargeResponse charge(@RequestBody ChargeRequest request,
                                 @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        String key = idempotencyKey != null ? idempotencyKey : "charge-" + request.getOrderId();
        return paymentService.charge(request.getOrderId(), request.getAmount(), request.getCustomerId(), key);
    }

    @PostMapping("/refund")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refund(@RequestBody RefundRequest request,
                       @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        String key = idempotencyKey != null ? idempotencyKey : "refund-" + request.getOrderId();
        paymentService.refund(request.getOrderId(), request.getCustomerId(), key);
    }
}

