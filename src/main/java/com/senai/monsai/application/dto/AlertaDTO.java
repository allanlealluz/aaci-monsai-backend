package com.senai.monsai.application.dto;

import com.senai.monsai.domain.entity.Alerta;

import java.util.List;

public record AlertaDTO(
        String id,
        Long idosoId,
        String idosoNome,
        List<String> motivos,
        String data,
        boolean visto
) {

    public static AlertaDTO from(Alerta alerta) {
        return new AlertaDTO(
                alerta.getId().toString(),
                alerta.getIdoso().getId(),
                alerta.getIdoso().getNome(),
                List.copyOf(alerta.getMotivos()),
                alerta.getDataHora().toString(),
                alerta.isVisto()
        );
    }
}
