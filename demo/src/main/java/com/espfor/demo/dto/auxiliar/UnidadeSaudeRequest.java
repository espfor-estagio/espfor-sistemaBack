package com.espfor.demo.dto.auxiliar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UnidadeSaudeRequest(
        @NotBlank(message = "Nome da unidade de saude e obrigatorio.")
        @Size(max = 150, message = "Nome deve ter no maximo 150 caracteres.")
        String nome,

        @Size(max = 30, message = "Sigla deve ter no maximo 30 caracteres.")
        String sigla,

        @Size(max = 255, message = "Endereco deve ter no maximo 255 caracteres.")
        String endereco,

        Boolean ativo
) {
}
