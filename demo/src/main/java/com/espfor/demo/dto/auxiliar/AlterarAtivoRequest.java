package com.espfor.demo.dto.auxiliar;

import jakarta.validation.constraints.NotNull;

public record AlterarAtivoRequest(
        @NotNull(message = "Campo ativo e obrigatorio.")
        Boolean ativo
) {
}
