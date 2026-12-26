package com.arghya.expensetracker.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI expenseTrackerOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Expense Tracker API")
                .version("1.0.0")
                .description("REST API for tracking expenses. Filter by category or date range, "
                        + "and read aggregated totals per category and per month.")
                .contact(new Contact().name("Arghya Bose"))
                .license(new License().name("MIT")));
    }
}
