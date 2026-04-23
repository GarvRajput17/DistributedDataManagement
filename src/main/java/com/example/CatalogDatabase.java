package com.example;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Database;

@Database
public class CatalogDatabase {
    private final JdbcTemplate jdbcTemplate;

    public CatalogDatabase(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ProductStockDto> findAllProductsWithStock() {
        String sql = """
            SELECT p.id, p.name, s.available_qty
            FROM products p
            JOIN inventory_stock s ON s.product_id = p.id
            ORDER BY p.id
            """;
        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new ProductStockDto(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getInt("available_qty")
                )
        );
    }
}
