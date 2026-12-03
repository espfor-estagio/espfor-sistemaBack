package com.espfor.demo.dto.palestra;

import jakarta.validation.constraints.NotNull;

public record AlterarLiberacaoPinRequest(
        @NotNull(message = "Informe se o PIN deve estar liberado ou bloqueado.")
        Boolean pinLiberado
) {
}
