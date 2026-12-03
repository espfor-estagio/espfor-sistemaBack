package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.enums.StatusPalestra;
import jakarta.validation.constraints.NotNull;

public record AlterarStatusPalestraRequest(
        @NotNull(message = "Novo status da palestra e obrigatorio.")
        StatusPalestra status
) {
}
