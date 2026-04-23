package com.example;

public class ProductStockDto {
    private final long id;
    private final String name;
    private final int availableQty;

    public ProductStockDto(long id, String name, int availableQty) {
        this.id = id;
        this.name = name;
        this.availableQty = availableQty;
    }

    public long getId() {
        return id;
    }
    public String getName() {
        return name;
    }
    public long getAvailableQty() {
        return availableQty;
    }

    
}
