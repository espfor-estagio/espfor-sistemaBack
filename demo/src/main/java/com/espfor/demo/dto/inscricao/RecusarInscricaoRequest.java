package com.espfor.demo.dto.inscricao;

import jakarta.validation.constraints.Size;

public record RecusarInscricaoRequest(
        @Size(max = 500, message = "Justificativa deve ter no maximo 500 caracteres.")
        String justificativa
) {
}
