package com.example.shipmentservice.api;

import com.example.shipmentservice.domain.ShipmentStatus;

// Used by the delivery fleet (or internal ops tool) to advance the shipment status.
public class UpdateShipmentStatusRequest {

    private ShipmentStatus status;

    public UpdateShipmentStatusRequest() {}

    public UpdateShipmentStatusRequest(ShipmentStatus status) {
        this.status = status;
    }

    public ShipmentStatus getStatus() { return status; }
    public void setStatus(ShipmentStatus status) { this.status = status; }
}
