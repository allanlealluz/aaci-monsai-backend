package com.senai.monsai.application.service;

import com.senai.monsai.application.dto.TelemetriaDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class MensagemMqttService {

    private final TelemetriaService telemetriaService;
    private final ObjectMapper objectMapper;

    @ServiceActivator(inputChannel = "mqttInputChannel")
    public void escutarHardware(Message<String> message) {
        try {
            TelemetriaDTO dto = objectMapper.readValue(message.getPayload(), TelemetriaDTO.class);
            telemetriaService.processarTelemetria(dto);
        } catch (JacksonException e) {
            log.error("[MQTT ERRO] Payload inválido ou mal formatado: {}. Erro: {}",
                    message.getPayload(), e.getMessage());
        } catch (SecurityException e) {
            log.error("[MQTT SEGURANÇA] Tentativa de violação detectada: {}", e.getMessage());
        } catch (Exception e) {
            log.error("[MQTT FATAL] Falha inesperada ao processar telemetria.", e);
        }
    }
}
