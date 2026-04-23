package com.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;


@RestController
@SpringBootApplication
public class MyApplication {

	@RequestMapping("/")
	String home() {
		return "Hello World!";
	}

	public static void main(String[] args) {
		SpringApplication.run(MyApplication.class, args);
	}




// Bean is simply an ovject that spring creates, owns, and manages
// in its container

// So, instead of writing:
/*  JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
	we let spring create the data source for use and hand to us when needed

	@bean tells the spring:
	"please create this object and register this as a bean"
	Spring will call this method once at startup.
Whatever object it returns (CommandLineRunner) becomes a managed Bean.
When Spring calls the method, it will auto-supply the argument JdbcTemplate jdbcTemplate (that’s dependency injection).
So: @Bean is a “factory method” for Spring-managed objects.
	
*/

@Bean
CommandLineRunner loadProducts(JdbcTemplate jdbcTemplate) {
    return args -> {
        jdbcTemplate.query(
                "SELECT p.id, p.name, s.available_qty " +
                "FROM products p JOIN inventory_stock s ON s.product_id = p.id ORDER BY p.id",
                (rs, rowNum) -> String.format(
                        "Product %d: %s (stock=%d)",
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getInt("available_qty"))
        ).forEach(System.out::println);
    };
}	}