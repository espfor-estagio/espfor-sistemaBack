package com.espfor.demo.dto.usuario;

import jakarta.validation.constraints.Size;

public record RecusarCadastroRequest(
        @Size(max = 500, message = "Justificativa deve ter no maximo 500 caracteres.")
        String justificativa
) {
}
