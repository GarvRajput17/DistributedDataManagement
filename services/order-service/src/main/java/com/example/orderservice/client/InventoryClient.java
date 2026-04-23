package com.example.orderservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/*
// This class is used to interact with the inventory service. When an order is placed,
// we need to reserve the stock for the products in the order, thus we need to call the inventory service.
// the method used to resrve the stock is through a POST request to the inventory service.
// since this invenotry service should be called asap when the order is placed, 
  we should make it a part of spring's bean object itself
  Using @Component annotation, springboot will have the authority to manage the lifecycle of this object,
  as soon as the order is placed, the inventory client will be instantiated, and the reserve method will be called.
    This, in spring is called dependency injection, and for this the type of call used is Synchronous HTTP.

    // later on this will be replaced with something like gRPC.

*/
// creating the bean object
@Component
public class InventoryClient {
    // resttemplate is an inbuilt class in springboot that is used to make HTTP requests.
    private final RestTemplate restTemplate;
    // baseUrl is the base URL of the inventory service.
    private final String baseUrl;
    // constructor
    // we need to inject the resttemplate and baseUrl into the constructor.
    // Why? Beacuse if we dont have these, the http request will not be made.
    public InventoryClient(RestTemplate restTemplate, @Value("${inventory.service.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }
    // core logic for reserving the stock
    // we have an object of type reserveStockRequest defined in stock request class


    public boolean reserve(Long orderId, Long productId, Integer quantity) {
        ReserveStockRequest req = new ReserveStockRequest(orderId, productId, quantity);
        // headers are used to set the content type of the request.
        HttpHeaders headers = new HttpHeaders();
        // the content type we are choosing here is json.
        // headers.setContentType(MediaType.APPLICATION_XML_VALUE);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Idempotency-Key", "inv-reserve-" + orderId + "-" + productId);
        // HttpEntity is a class that is used to wrap the request body and headers
        HttpEntity<ReserveStockRequest> entity = new HttpEntity<>(req, headers);
        ReserveStockResponse response = restTemplate.postForObject(
                baseUrl + "/internal/inventory/reserve", entity, ReserveStockResponse.class);
        return response != null && response.success();
    }

    public void release(Long orderId, Long productId, Integer quantity) {
        ReserveStockRequest req = new ReserveStockRequest(orderId, productId, quantity);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Idempotency-Key", "inv-release-" + orderId + "-" + productId);
        HttpEntity<ReserveStockRequest> entity = new HttpEntity<>(req, headers);
        restTemplate.postForLocation(baseUrl + "/internal/inventory/release", entity);
    }

    public record ReserveStockRequest(Long orderId, Long productId, Integer quantity) {}
    public record ReserveStockResponse(boolean success, String message) {}
}

