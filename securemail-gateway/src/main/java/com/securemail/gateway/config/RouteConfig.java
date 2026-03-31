package com.securemail.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RouteConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("auth-service", r -> r
                        .path("/api/auth/**", "/api/admin/**")
                        .uri("http://localhost:8081"))
                .route("document-service", r -> r
                        .path("/api/documents/**", "/api/keys/**")
                        .uri("http://localhost:8082"))
                .route("email-service", r -> r
                        .path("/api/email/**")
                        .uri("http://localhost:8083"))
                .route("sync-service", r -> r
                        .path("/api/sync/**", "/api/reports/**")
                        .uri("http://localhost:8084"))
                .build();
    }
}
