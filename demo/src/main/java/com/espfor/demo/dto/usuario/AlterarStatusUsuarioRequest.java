package com.espfor.demo.dto.usuario;

import com.espfor.demo.model.enums.StatusUsuario;
import jakarta.validation.constraints.NotNull;

public record AlterarStatusUsuarioRequest(
        @NotNull(message = "Status e obrigatorio.")
        StatusUsuario status
) {
}
