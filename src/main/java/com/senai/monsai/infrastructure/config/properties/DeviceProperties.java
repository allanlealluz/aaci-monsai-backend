package com.senai.monsai.infrastructure.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "monsai.device")
public record DeviceProperties(String apiKey) {
}
