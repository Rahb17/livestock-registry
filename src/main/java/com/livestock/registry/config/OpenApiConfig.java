package com.livestock.registry.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI livestockRegistryOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Livestock Registry Mini-Service API")
                        .version("1.0.0")
                        .description("REST API for managing farmers, animals, and vaccinations.")
                        .contact(new Contact().name("Livestock Registry Team")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development Server")
                ));
    }
}
