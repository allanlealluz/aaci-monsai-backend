package com.senai.monsai.application.dto;

import com.senai.monsai.domain.entity.Idoso;

public record IdosoResponseDTO(
        Long id,
        String nome,
        String cpf,
        String email,
        Long asiloId,
        DispositivoResponseDTO dispositivo,
        boolean ativo
) {

    public static IdosoResponseDTO from(Idoso idoso) {
        return new IdosoResponseDTO(
                idoso.getId(),
                idoso.getNome(),
                idoso.getCpf(),
                idoso.getEmail(),
                idoso.getAsilo() != null ? idoso.getAsilo().getId() : null,
                idoso.getDispositivo() != null
                        ? DispositivoResponseDTO.from(idoso.getDispositivo())
                        : null,
                idoso.isAtivo()
        );
    }
}
