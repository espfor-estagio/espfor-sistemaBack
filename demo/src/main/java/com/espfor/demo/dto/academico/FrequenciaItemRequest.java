package com.espfor.demo.dto.academico;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FrequenciaItemRequest(
        @NotNull(message = "ID do aluno e obrigatorio.")
        Long alunoId,

        @NotNull(message = "Indicador de presenca e obrigatorio.")
        Boolean presente,

        @Size(max = 500, message = "Observacao deve ter no maximo 500 caracteres.")
        String observacao
) {
}
