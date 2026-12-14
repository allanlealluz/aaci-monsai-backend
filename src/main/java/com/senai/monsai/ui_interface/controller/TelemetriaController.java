package com.senai.monsai.ui_interface.controller;

import com.senai.monsai.application.dto.AlertaDTO;
import com.senai.monsai.application.dto.TelemetriaDTO;
import com.senai.monsai.application.service.TelemetriaService;
import com.senai.monsai.infrastructure.config.MqttGateway;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/telemetria")
@RequiredArgsConstructor
@Tag(name = "Telemetria e IoT", description = "Recepção de dados das pulseiras e gestão de alertas")
public class TelemetriaController {

    private final TelemetriaService telemetriaService;
    private final MqttGateway mqttGateway;

    @PostMapping
    @Operation(summary = "Registra telemetria", description = "Envia dados de telemetria para processamento em tempo real")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(
                            name = "Telemetria Padrão",
                            value = """
                            {
                              "idoso_id": 1,
                              "pulseira_id": "MON-313",
                              "data_hora": "2026-03-10T11:00:00",
                              "sinal_vital": {
                                "sinal_vital_id": "SV-001",
                                "frequencia_cardiaca_bpm": 75,
                                "temperatura_c": 36.5,
                                "movimento": {
                                  "aceleracao": {"x": 0.1, "y": 0.0, "z": 9.8},
                                  "queda_detectada": false
                                }
                              },
                              "localizacao": {"latitude": -23.55, "longitude": -46.63, "precisao_metro": 5.0},
                              "status_do_dispositivo": {
                                "status_id": "ST-001",
                                "ultimo_contato": "2026-03-10T10:59:00",
                                "nivel_bateria": 85,
                                "status_pulseira": "ATIVO"
                              }
                            }
                            """
                    )
            )
    )
    public ResponseEntity<String> receberTelemetria(@Valid @RequestBody TelemetriaDTO dto) {
        telemetriaService.processarTelemetria(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body("Dados de telemetria processados e analisados com sucesso!");
    }

    @GetMapping("/alertas-mock")
    @Operation(summary = "Alertas mockados (apenas para testes antigos)")
    public ResponseEntity<List<String>> buscarAlertasMock() {
        return ResponseEntity.ok(List.of(
                "⚠️ ANOMALIA CARDÍACA: BPM registrado em 125",
                "🔋 BATERIA FRACA: Dispositivo com apenas 10%"
        ));
    }

    @GetMapping("/ultima")
    @Operation(summary = "Última leitura por pulseira", description = "Retorna o cache em memória das últimas telemetrias")
    public ResponseEntity<Map<String, TelemetriaDTO>> getUltimaTelemetria() {
        Map<String, TelemetriaDTO> ultimas = telemetriaService.getUltimasTelemetrias();
        if (ultimas.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(ultimas);
    }

    @GetMapping("/alertas-recentes")
    @Operation(summary = "Alertas em Tempo Real", description = "Retorna os alertas persistidos, mais recentes primeiro")
    public ResponseEntity<List<AlertaDTO>> getAlertasRecentes() {
        return ResponseEntity.ok(telemetriaService.listarAlertasRecentes());
    }

    @PatchMapping("/alertas/{id}/visto")
    @Operation(summary = "Marcar alerta como visto")
    public ResponseEntity<Void> marcarAlertaComoVisto(@PathVariable UUID id) {
        telemetriaService.marcarAlertaComoVisto(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/comando-led")
    @Operation(summary = "Enviar comando para ligar o LED da pulseira")
    public ResponseEntity<String> enviarComandoLed() {
        mqttGateway.sendToMqtt("LIGAR_LED", "monsai/comandos");
        return ResponseEntity.ok("Comando de ativação enviado para o Broker MQTT!");
    }
}
