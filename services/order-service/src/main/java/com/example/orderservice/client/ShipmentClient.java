package com.example.orderservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/*
 * Calls our internal shipment-service (our own delivery fleet microservice, analogous to DHL
 * but running as a dedicated service). Triggered by order-service right after payment succeeds.
 *
 * Communication: synchronous HTTP (RestTemplate), same pattern as InventoryClient / PaymentClient.
 */
@Component
public class ShipmentClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public ShipmentClient(RestTemplate restTemplate,
                          @Value("${shipment.service.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    // Creates a shipment record in shipment-service; returns true if created successfully.
    // A false / exception here triggers full compensation in the saga (refund + release stock).
    public boolean createShipment(Long orderId) {
        try {
            CreateShipmentRequest req = new CreateShipmentRequest(orderId);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Idempotency-Key", "ship-create-" + orderId);
            HttpEntity<CreateShipmentRequest> entity = new HttpEntity<>(req, headers);
            CreateShipmentResponse response = restTemplate.postForObject(
                    baseUrl + "/shipments", entity, CreateShipmentResponse.class);
            return response != null && response.shipmentId() != null;
        } catch (Exception e) {
            return false;
        }
    }

    public record CreateShipmentRequest(Long orderId) {}
    public record CreateShipmentResponse(Long shipmentId, Long orderId, String status) {}
}
