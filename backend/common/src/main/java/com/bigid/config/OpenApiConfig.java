package com.bigid.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_SCHEME = "bearer-jwt";

    @Bean
    OpenAPI bigIdOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("BIGID API")
                        .version("1.0.0")
                        .description("""
                                Location-based social API for BIGID.
                                Register or log in to receive a JWT, then click Authorize and paste the token.
                                Public reads include the feed, post details, maps, and media.
                                """)
                        .contact(new Contact().name("BIGID").email("demo@bigid.local"))
                        .license(new License().name("Proprietary")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local API"),
                        new Server().url("http://localhost:8088").description("Docker Compose UI proxy")))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .name(BEARER_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the JWT returned by /api/v1/auth/login or /api/v1/auth/register")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
