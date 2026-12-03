package com.espfor.demo.dto.palestra;

import jakarta.validation.constraints.NotNull;

public record InscricaoPalestraRequest(
        @NotNull(message = "Unidade de saude e obrigatoria.")
        Long unidadeSaudeId
) {
}
