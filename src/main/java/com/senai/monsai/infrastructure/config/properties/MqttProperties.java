package com.senai.monsai.infrastructure.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "monsai.mqtt")
public record MqttProperties(
        String brokerUrl,
        String clientId,
        String topic,
        String alertTopic,
        String username,
        String password,
        int qos,
        boolean autoStartup
) {
}
