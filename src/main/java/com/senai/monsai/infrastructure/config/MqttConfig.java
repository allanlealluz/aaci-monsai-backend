package com.senai.monsai.infrastructure.config;

import com.senai.monsai.infrastructure.config.properties.MqttProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.core.MessageProducer;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class MqttConfig {

    private final MqttProperties properties;

    @Bean
    public MqttPahoClientFactory mqttClientFactory() {
        DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
        MqttConnectOptions options = new MqttConnectOptions();
        options.setServerURIs(new String[]{properties.brokerUrl()});
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);

        if (properties.username() != null && !properties.username().isBlank()) {
            options.setUserName(properties.username());
            options.setPassword(properties.password() == null ? new char[0] : properties.password().toCharArray());
        }

        factory.setConnectionOptions(options);
        return factory;
    }

    // --- SAÍDA ---
    @Bean
    public MessageChannel mqttOutboundChannel() {
        return new DirectChannel();
    }

    @Bean
    @ServiceActivator(inputChannel = "mqttOutboundChannel")
    public MessageHandler outbound() {
        MqttPahoMessageHandler handler =
                new MqttPahoMessageHandler(properties.clientId() + "-out", mqttClientFactory());
        handler.setAsync(true);
        handler.setDefaultTopic(properties.topic());
        handler.setDefaultQos(properties.qos());
        return handler;
    }

    // --- ENTRADA ---
    @Bean
    public MessageChannel mqttInputChannel() {
        return new DirectChannel();
    }

    @Bean
    public MessageProducer inbound() {
        MqttPahoMessageDrivenChannelAdapter adapter = new MqttPahoMessageDrivenChannelAdapter(
                properties.clientId() + "-sub",
                mqttClientFactory(),
                properties.topic(),
                properties.alertTopic()
        );
        adapter.setOutputChannel(mqttInputChannel());
        adapter.setQos(properties.qos());
        adapter.setAutoStartup(properties.autoStartup());
        adapter.setErrorChannelName("mqttErrorChannel");
        return adapter;
    }

    @Bean
    public MessageChannel mqttErrorChannel() {
        return new DirectChannel();
    }

    @ServiceActivator(inputChannel = "mqttErrorChannel")
    public void handleMqttError(Message<?> message) {
        log.error("[MONSAI - MQTT] Falha na comunicação com o broker. payload={}", message.getPayload());
    }
}
