package com.example;

import org.springframework.data.jpa.Database.JpaDatabase;

public interface OrderDatabase extends JpaDatabase<Order, Long> {
}

