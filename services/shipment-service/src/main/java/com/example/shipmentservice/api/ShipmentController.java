package com.example.shipmentservice.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.shipmentservice.service.ShipmentApplicationService;

@RestController
@RequestMapping("/shipments")
public class ShipmentController {

    private final ShipmentApplicationService shipmentService;

    public ShipmentController(ShipmentApplicationService shipmentService) {
        this.shipmentService = shipmentService;
    }

    // Called internally by order-service after a successful payment.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentResponse createShipment(@RequestBody CreateShipmentRequest request) {
        return shipmentService.createShipment(request.getOrderId(), 0L);
    }

    // Called by the delivery fleet or ops dashboard to advance status (e.g. SHIPPED, DELIVERED).
    @PutMapping("/{orderId}/status")
    public ShipmentResponse updateStatus(@PathVariable Long orderId,
                                         @RequestBody UpdateShipmentStatusRequest request) {
        return shipmentService.updateStatus(orderId, request.getStatus());
    }

    // Customer / order-service can poll current delivery status.
    @GetMapping("/{orderId}")
    public ShipmentResponse getShipment(@PathVariable Long orderId) {
        return shipmentService.getShipment(orderId);
    }
}
