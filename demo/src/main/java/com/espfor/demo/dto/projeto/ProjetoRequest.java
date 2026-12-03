package com.espfor.demo.dto.projeto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record ProjetoRequest(
        @NotBlank(message = "Nome do projeto e obrigatorio.")
        @Size(max = 200, message = "Nome do projeto deve ter no maximo 200 caracteres.")
        String nome,

        @NotBlank(message = "Responsavel pelo projeto e obrigatorio.")
        @Size(max = 150, message = "Responsavel deve ter no maximo 150 caracteres.")
        String responsavel,

        String descricao,

        @NotNull(message = "Data inicial do projeto e obrigatoria.")
        LocalDate dataInicio,

        @NotNull(message = "Data final do projeto e obrigatoria.")
        LocalDate dataFim,

        List<Long> cursoIds
) {
}
