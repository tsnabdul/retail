package com.aone.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import java.util.Map;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AuthInterceptor auth;

    public WebConfig(AuthInterceptor auth) {
        this.auth = auth;
    }

    @Override
    public void addInterceptors(InterceptorRegistry r) {
        r.addInterceptor(auth).addPathPatterns(
                "/api/orders/**", "/api/rides", "/api/rides/*", "/api/bookings/**", "/api/trips/*/book", "/api/me")
                .excludePathPatterns("/api/rides/estimate");
    }

    @Override
    public void addCorsMappings(CorsRegistry r) {
        // Open for local development; restrict allowedOrigins before deploying.
        r.addMapping("/api/**").allowedOrigins("*").allowedMethods("GET", "POST", "PATCH", "OPTIONS");
    }

    /** Returns errors as {"error": "..."} so every client can show the message. */
    @RestControllerAdvice
    public static class Errors {
        @ExceptionHandler(ResponseStatusException.class)
        public ResponseEntity<Map<String, String>> handle(ResponseStatusException e) {
            return ResponseEntity.status(e.getStatusCode()).body(Map.of("error", e.getReason() == null ? "Error" : e.getReason()));
        }
    }
}
