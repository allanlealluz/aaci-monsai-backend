package com.senai.monsai.infrastructure.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "monsai.admin")
public record AdminProperties(String email, String password) {
}
