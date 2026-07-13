package com.adventure.book.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI adventureBookOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Adventure Book API")
                        .description("REST API for browsing and playing adventure books")
                        .version("1.0.0"));
    }
}
