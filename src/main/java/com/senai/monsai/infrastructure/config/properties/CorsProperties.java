package com.senai.monsai.infrastructure.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "monsai.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
