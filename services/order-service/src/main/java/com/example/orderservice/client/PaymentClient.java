package com.example.orderservice.client;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class PaymentClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public PaymentClient(RestTemplate restTemplate,
                         @Value("${payment.service.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public boolean charge(Long orderId, BigDecimal amount) {
        ChargeRequest req = new ChargeRequest(orderId, amount);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Idempotency-Key", "pay-charge-" + orderId);
        HttpEntity<ChargeRequest> entity = new HttpEntity<>(req, headers);
        ChargeResponse resp = restTemplate.postForObject(baseUrl + "/internal/payments/charge", entity, ChargeResponse.class);
        return resp != null && resp.success();
    }

    // Compensating transaction: refund a previously charged order (e.g. shipment creation failed).
    public void refund(Long orderId) {
        RefundRequest req = new RefundRequest(orderId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Idempotency-Key", "pay-refund-" + orderId);
        HttpEntity<RefundRequest> entity = new HttpEntity<>(req, headers);
        restTemplate.postForLocation(baseUrl + "/internal/payments/refund", entity);
    }

    public record ChargeRequest(Long orderId, BigDecimal amount) {}
    public record ChargeResponse(boolean success, String message) {}
    public record RefundRequest(Long orderId) {}
}

