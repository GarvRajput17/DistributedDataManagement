package com.example;

import java.util.List;

import org.springframework.data.jpa.Database.JpaDatabase;

/**
 * JPA Database for Product entity.
 */
public interface ProductDatabase extends JpaDatabase<Product, Long> {

    List<Product> findByActiveTrue();

    List<Product> findByNameContainingIgnoreCase(String namePart);
}

