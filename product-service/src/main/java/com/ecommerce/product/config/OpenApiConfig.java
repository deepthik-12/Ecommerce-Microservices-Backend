package com.ecommerce.product.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SCHEME = "bearerAuth";

    @Bean
    public OpenAPI productServiceOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Ecommerce Product Catalog Service API")
                .version("1.0.0")
                .description("Category management, product CRUD, browsing by category, and keyword search.")
                .contact(new Contact().name("Ecommerce Backend Team")))
            .addSecurityItem(new SecurityRequirement().addList(SCHEME))
            .components(new Components().addSecuritySchemes(
                SCHEME,
                new SecurityScheme().name(SCHEME).type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
            ));
    }
}
