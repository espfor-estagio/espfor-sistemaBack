package com.espfor.demo.dto.academico;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LancarNotaRequest(
        @NotNull(message = "ID do aluno e obrigatorio.")
        Long alunoId,

        @NotBlank(message = "Descricao da avaliacao e obrigatoria.")
        @Size(max = 150, message = "Descricao da avaliacao deve ter no maximo 150 caracteres.")
        String descricaoAvaliacao,

        Double valorNumerico,

        @Size(max = 50, message = "Conceito deve ter no maximo 50 caracteres.")
        String conceito,

        @Size(max = 500, message = "Observacao deve ter no maximo 500 caracteres.")
        String observacao
) {
}
