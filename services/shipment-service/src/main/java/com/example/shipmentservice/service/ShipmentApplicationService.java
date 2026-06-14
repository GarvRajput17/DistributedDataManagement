package com.example.shipmentservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.shipmentservice.api.ShipmentResponse;
import com.example.shipmentservice.domain.Shipment;
import com.example.shipmentservice.domain.ShipmentStatus;
import com.example.shipmentservice.repo.ShipmentDatabase;

@Service
public class ShipmentApplicationService {

    private final ShipmentDatabase shipmentDatabase;
    private final ShipmentOutboxService outboxService;

    public ShipmentApplicationService(ShipmentDatabase shipmentDatabase, ShipmentOutboxService outboxService) {
        this.shipmentDatabase = shipmentDatabase;
        this.outboxService = outboxService;
    }

    // Called by order-service after an order is paid — creates the initial shipment record.
    @Transactional
    public ShipmentResponse createShipment(Long orderId, Long customerId) {
        Shipment existing = shipmentDatabase.findByOrderId(orderId).orElse(null);
        if (existing != null) {
            outboxService.enqueueShipmentEvent(orderId, "SHIPMENT_CREATE_REPLAY", "shipment already existed");
            return toResponse(existing);
        }
        
        // Simulating random failure for testing SAGA compensation
        if (orderId % 10 == 7) { 
             outboxService.enqueueShipmentEvent(orderId, "SHIPMENT_FAILED", 
                 String.format("{\"reason\":\"Shipping partner unavailable\", \"customerId\":%d}", customerId));
             return null;
        }

        Shipment shipment = new Shipment(orderId);
        shipment = shipmentDatabase.save(shipment);
        outboxService.enqueueShipmentEvent(orderId, "SHIPMENT_CREATED", "shipment created with ACCEPTED status");
        return toResponse(shipment);
    }

    // Called by the delivery fleet / ops dashboard to advance the shipment lifecycle.
    @Transactional
    public ShipmentResponse updateStatus(Long orderId, ShipmentStatus newStatus) {
        Shipment shipment = shipmentDatabase.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Shipment not found for order: " + orderId));
        shipment.updateStatus(newStatus);
        shipment = shipmentDatabase.save(shipment);
        outboxService.enqueueShipmentEvent(orderId, "SHIPMENT_STATUS_UPDATED", "status changed to " + newStatus);
        return toResponse(shipment);
    }

    @Transactional(readOnly = true)
    public ShipmentResponse getShipment(Long orderId) {
        Shipment shipment = shipmentDatabase.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Shipment not found for order: " + orderId));
        return toResponse(shipment);
    }

    private ShipmentResponse toResponse(Shipment shipment) {
        ShipmentResponse response = new ShipmentResponse();
        response.setShipmentId(shipment.getId());
        response.setOrderId(shipment.getOrderId());
        response.setStatus(shipment.getStatus());
        response.setCreatedAt(shipment.getCreatedAt());
        response.setUpdatedAt(shipment.getUpdatedAt());
        return response;
    }
}
