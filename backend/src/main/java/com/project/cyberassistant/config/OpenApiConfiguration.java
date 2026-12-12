package com.project.cyberassistant.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    private static final String BEARER_SCHEME_NAME = "BearerAuth";

    @Bean
    public OpenAPI cyberAssistantOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI-Powered Cybersecurity Knowledge & Awareness Assistant API")
                        .version("1.0.0")
                        .description("REST API for the RAG-powered Cybersecurity Knowledge & Awareness Assistant (Spring Boot 3.5 + Spring AI 1.1 + ChromaDB + PostgreSQL).")
                        .contact(new Contact().name("Cybersecurity Awareness Assistant Team")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME_NAME,
                                new SecurityScheme()
                                        .name(BEARER_SCHEME_NAME)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")));
    }
}
