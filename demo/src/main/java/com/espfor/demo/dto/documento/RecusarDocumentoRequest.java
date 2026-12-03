package com.espfor.demo.dto.documento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecusarDocumentoRequest(
        @NotBlank(message = "Justificativa da recusa e obrigatoria.")
        @Size(max = 500, message = "Justificativa deve ter no maximo 500 caracteres.")
        String justificativa
) {
}
