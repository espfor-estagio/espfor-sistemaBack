package com.espfor.demo.dto.auxiliar;

import com.espfor.demo.model.enums.EscalaTipo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TipoAvaliacaoRequest(
        @NotBlank(message = "Nome do tipo de avaliacao e obrigatorio.")
        @Size(max = 150, message = "Nome deve ter no maximo 150 caracteres.")
        String nome,

        @Size(max = 255, message = "Descricao deve ter no maximo 255 caracteres.")
        String descricao,

        EscalaTipo escalaTipo,

        Double valorMinimo,

        Double valorMaximo,

        Boolean ativo
) {
}
