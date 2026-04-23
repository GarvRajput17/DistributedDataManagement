package com.example.shipmentservice.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.shipmentservice.domain.Shipment;

public interface ShipmentDatabase extends JpaRepository<Shipment, Long> {
    Optional<Shipment> findByOrderId(Long orderId);
}

