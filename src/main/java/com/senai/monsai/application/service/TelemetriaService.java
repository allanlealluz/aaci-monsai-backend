package com.senai.monsai.application.service;

import com.senai.monsai.application.dto.AlertaDTO;
import com.senai.monsai.application.dto.TelemetriaDTO;
import com.senai.monsai.domain.entity.Alerta;
import com.senai.monsai.domain.entity.Dispositivo;
import com.senai.monsai.domain.entity.FaixaReferencia;
import com.senai.monsai.domain.entity.MensagemMqtt;
import com.senai.monsai.domain.exception.RecursoNaoEncontradoException;
import com.senai.monsai.domain.exception.RegraNegocioException;
import com.senai.monsai.domain.repository.AlertaRepository;
import com.senai.monsai.domain.repository.DispositivoRepository;
import com.senai.monsai.domain.repository.FaixaReferenciaRepository;
import com.senai.monsai.domain.repository.MensagemMqttRepository;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelemetriaService {

    private static final int BPM_MIN_PADRAO = 60;
    private static final int BPM_MAX_PADRAO = 100;
    private static final double TEMP_MIN_PADRAO = 35.5;
    private static final double TEMP_MAX_PADRAO = 37.5;
    private static final int BATERIA_CRITICA = 15;

    private final DispositivoRepository dispositivoRepository;
    private final MensagemMqttRepository mensagemRepository;
    private final FaixaReferenciaRepository faixaRepository;
    private final AlertaRepository alertaRepository;

    /**
     * Última leitura por pulseira, usada para o monitoramento em tempo real.
     * É um cache em memória (não substitui o histórico persistido em mensagens_telemetria).
     */
    @Getter
    private final Map<String, TelemetriaDTO> ultimasTelemetrias = new ConcurrentHashMap<>();

    @Transactional
    public void processarTelemetria(TelemetriaDTO dto) {
        validarContrato(dto);

        Dispositivo dispositivo = dispositivoRepository.findBySerial(dto.pulseiraId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Dispositivo " + dto.pulseiraId() + " não cadastrado."));

        if (dispositivo.getIdoso() == null
                || !dispositivo.getIdoso().getId().equals(dto.idosoId())) {
            throw new SecurityException("Incompatibilidade entre dispositivo e paciente.");
        }

        dispositivo.setNivelBateria(dto.statusDoDispositivo().nivelBateria());
        dispositivo.setStatusDispositivo(dto.statusDoDispositivo().statusDispositivo());
        dispositivo.setUltimoContato(LocalDateTime.now());
        dispositivoRepository.save(dispositivo);

        MensagemMqtt historico = new MensagemMqtt();
        historico.setDispositivo(dispositivo);
        historico.setFrequenciaCardiaca(dto.sinalVital().frequenciaCardiacaBpm());
        historico.setTemperatura(dto.sinalVital().temperaturaC());
        historico.setQuedaDetectada(dto.sinalVital().movimento().quedaDetectada());
        historico.setLatitude(dto.localizacao().latitude());
        historico.setLongitude(dto.localizacao().longitude());
        historico.setDataRecebimento(LocalDateTime.now());
        mensagemRepository.save(historico);

        analisarSinaisEGerarAlertas(dto, dispositivo);
        ultimasTelemetrias.put(dto.pulseiraId(), dto);

        log.debug("Telemetria processada para o idoso {}", dto.idosoId());
    }

    @Transactional(readOnly = true)
    public List<AlertaDTO> listarAlertasRecentes() {
        return alertaRepository.findAllByOrderByDataHoraDesc()
                .stream()
                .map(AlertaDTO::from)
                .toList();
    }

    @Transactional
    public void marcarAlertaComoVisto(UUID alertaId) {
        Alerta alerta = alertaRepository.findById(alertaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alerta não encontrado."));
        alerta.setVisto(true);
        alertaRepository.save(alerta);
    }

    private void analisarSinaisEGerarAlertas(TelemetriaDTO dto, Dispositivo dispositivo) {
        List<String> motivosAlerta = new ArrayList<>();
        Long idosoId = dispositivo.getIdoso().getId();

        FaixaReferencia faixa = faixaRepository.findByIdosoId(idosoId).orElse(null);

        if (Boolean.TRUE.equals(dto.sinalVital().movimento().quedaDetectada())) {
            motivosAlerta.add("🚨 CRÍTICO: Queda detectada!");
        }

        int bpm = dto.sinalVital().frequenciaCardiacaBpm();
        int minBpm = (faixa != null && faixa.getMinBpm() != null) ? faixa.getMinBpm() : BPM_MIN_PADRAO;
        int maxBpm = (faixa != null && faixa.getMaxBpm() != null) ? faixa.getMaxBpm() : BPM_MAX_PADRAO;

        if (bpm < minBpm || bpm > maxBpm) {
            motivosAlerta.add("⚠️ ANOMALIA CARDÍACA: BPM " + bpm
                    + " (Fora da faixa: " + minBpm + "-" + maxBpm + ")");
        }

        double temp = dto.sinalVital().temperaturaC();
        double minT = (faixa != null && faixa.getMinTemp() != null) ? faixa.getMinTemp() : TEMP_MIN_PADRAO;
        double maxT = (faixa != null && faixa.getMaxTemp() != null) ? faixa.getMaxTemp() : TEMP_MAX_PADRAO;

        if (temp < minT || temp > maxT) {
            motivosAlerta.add("⚠️ TEMPERATURA ANORMAL: " + temp
                    + " °C (Limite: " + minT + "-" + maxT + ")");
        }

        if (dto.statusDoDispositivo().nivelBateria() <= BATERIA_CRITICA) {
            motivosAlerta.add("🔋 BATERIA FRACA");
        }

        if (!motivosAlerta.isEmpty()) {
            registrarAlerta(dispositivo, motivosAlerta);
        }
    }

    private void registrarAlerta(Dispositivo dispositivo, List<String> motivos) {
        Alerta alerta = Alerta.builder()
                .idoso(dispositivo.getIdoso())
                .motivos(motivos)
                .dataHora(LocalDateTime.now())
                .visto(false)
                .build();

        alertaRepository.save(alerta);

        log.warn("Alerta gerado para o idoso {}: {}", dispositivo.getIdoso().getId(), motivos);
    }

    private void validarContrato(TelemetriaDTO dto) {
        if (dto == null
                || dto.pulseiraId() == null || dto.pulseiraId().isBlank()
                || dto.idosoId() == null
                || dto.sinalVital() == null
                || dto.sinalVital().frequenciaCardiacaBpm() == null
                || dto.sinalVital().temperaturaC() == null
                || dto.sinalVital().movimento() == null
                || dto.localizacao() == null
                || dto.statusDoDispositivo() == null
                || dto.statusDoDispositivo().nivelBateria() == null) {
            throw new RegraNegocioException("Payload de telemetria incompleto.");
        }
    }
}
