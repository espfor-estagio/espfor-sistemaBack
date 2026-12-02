package com.espfor.demo.dto.auxiliar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaProfissionalRequest(
        @NotBlank(message = "Nome da categoria profissional e obrigatorio.")
        @Size(max = 150, message = "Nome deve ter no maximo 150 caracteres.")
        String nome,

        @Size(max = 255, message = "Descricao deve ter no maximo 255 caracteres.")
        String descricao,

        Boolean ativo
) {
}
