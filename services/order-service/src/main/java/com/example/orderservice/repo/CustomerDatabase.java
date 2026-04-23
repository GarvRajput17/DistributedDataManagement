package com.example.orderservice.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.orderservice.domain.Customer;

public interface CustomerDatabase extends JpaRepository<Customer, Long> {
    Optional<Customer> findByEmail(String email);
}

