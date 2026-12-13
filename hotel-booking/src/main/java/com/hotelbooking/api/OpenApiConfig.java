package com.hotelbooking.api;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI at /swagger-ui.html, raw spec at /v3/api-docs. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI hotelBookingApi() {
        return new OpenAPI().info(new Info()
                .title("Hotel Booking API")
                .version("1.0")
                .description("Add properties, search availability, book, pay and cancel."));
    }
}
