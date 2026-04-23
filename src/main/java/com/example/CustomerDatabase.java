package com.example;

import java.util.Optional;

import org.springframework.data.jpa.Database.JpaDatabase;

public interface CustomerDatabase extends JpaDatabase<Customer, Long> {

    Optional<Customer> findByEmail(String email);
}

