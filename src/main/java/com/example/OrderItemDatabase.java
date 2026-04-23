package com.example;

import org.springframework.data.jpa.Database.JpaDatabase;

public interface OrderItemDatabase extends JpaDatabase<OrderItem, Long> {
}

