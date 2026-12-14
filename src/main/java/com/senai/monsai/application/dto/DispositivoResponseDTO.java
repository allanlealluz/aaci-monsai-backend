package com.senai.monsai.application.dto;

import com.senai.monsai.domain.entity.Dispositivo;
import com.senai.monsai.domain.enums.StatusDispositivo;

import java.time.LocalDateTime;

public record DispositivoResponseDTO(
        String id,
        String serial,
        Integer nivelBateria,
        StatusDispositivo statusDispositivo,
        LocalDateTime ultimoContato
) {

    public static DispositivoResponseDTO from(Dispositivo dispositivo) {
        return new DispositivoResponseDTO(
                dispositivo.getId(),
                dispositivo.getSerial(),
                dispositivo.getNivelBateria(),
                dispositivo.getStatusDispositivo(),
                dispositivo.getUltimoContato()
        );
    }
}
