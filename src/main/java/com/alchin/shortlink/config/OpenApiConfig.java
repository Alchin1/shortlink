package com.alchin.shortlink.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI shortlinkOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Shortlink API")
                        .version("1.0.0")
                        .description("""
                                REST API for Shortlink. Browser clients authenticate with an HttpOnly session cookie \
                                (state-changing requests must echo the XSRF-TOKEN cookie in the X-XSRF-TOKEN header). \
                                API clients can call POST /api/auth/token and send the returned token as \
                                `Authorization: Bearer <token>`; bearer requests do not need a CSRF token.""")
                        .license(new License().name("MIT")))
                .components(new Components()
                        .addSecuritySchemes("bearer", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}
