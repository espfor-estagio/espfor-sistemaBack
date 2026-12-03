package com.espfor.demo.dto.palestra;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmarPresencaPinRequest(
        @NotBlank(message = "Codigo PIN e obrigatorio.")
        @Size(max = 12, message = "Codigo PIN invalido.")
        String codigoPin
) {
}
