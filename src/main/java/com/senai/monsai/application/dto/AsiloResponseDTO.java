package com.senai.monsai.application.dto;

import com.senai.monsai.domain.entity.Asilo;

public record AsiloResponseDTO(
        Long id,
        String nome,
        String cnpj,
        String endereco,
        boolean ativo
) {

    public static AsiloResponseDTO from(Asilo asilo) {
        return new AsiloResponseDTO(
                asilo.getId(),
                asilo.getNome(),
                asilo.getCnpj(),
                asilo.getEndereco(),
                asilo.isAtivo()
        );
    }
}
