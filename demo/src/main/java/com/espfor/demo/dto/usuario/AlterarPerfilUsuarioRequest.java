package com.espfor.demo.dto.usuario;

import com.espfor.demo.model.enums.PerfilUsuario;
import jakarta.validation.constraints.NotNull;

public record AlterarPerfilUsuarioRequest(
        @NotNull(message = "Perfil e obrigatorio.")
        PerfilUsuario perfil
) {
}
