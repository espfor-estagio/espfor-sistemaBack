package com.espfor.demo.dto.curso;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CursoRequest(
        Long projetoId,

        @NotBlank(message = "Nome do curso e obrigatorio.")
        @Size(max = 200, message = "Nome do curso deve ter no maximo 200 caracteres.")
        String nome,

        @NotNull(message = "Carga horaria e obrigatoria.")
        @Positive(message = "Carga horaria deve ser maior que zero.")
        Integer cargaHoraria,

        @NotNull(message = "Quantidade de vagas e obrigatoria.")
        @Positive(message = "Quantidade de vagas deve ser maior que zero.")
        Integer quantidadeVagas,

        String descricaoCatalogo,

        @NotNull(message = "Data inicial do curso e obrigatoria.")
        LocalDate dataInicio,

        @NotNull(message = "Data final do curso e obrigatoria.")
        LocalDate dataFim,

        @Size(max = 255, message = "Dias e horarios devem ter no maximo 255 caracteres.")
        String diasHorarios,

        LocalDate inscricaoInicio,
        LocalDate inscricaoFim,
        Boolean ativo
) {
}
