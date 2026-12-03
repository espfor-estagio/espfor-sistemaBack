package com.espfor.demo.dto.turma;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record TurmaRequest(
        @NotBlank(message = "Nome da turma e obrigatorio.")
        @Size(max = 150, message = "Nome da turma deve ter no maximo 150 caracteres.")
        String nome,

        @NotBlank(message = "Dias da semana sao obrigatorios.")
        @Size(max = 150, message = "Dias da semana devem ter no maximo 150 caracteres.")
        String diasSemana,

        @NotBlank(message = "Horarios sao obrigatorios.")
        @Size(max = 150, message = "Horarios devem ter no maximo 150 caracteres.")
        String horarios,

        @Size(max = 150, message = "Sala/ambiente deve ter no maximo 150 caracteres.")
        String salaAmbiente,

        @NotNull(message = "Data inicial da turma e obrigatoria.")
        LocalDate dataInicio,

        @NotNull(message = "Data final da turma e obrigatoria.")
        LocalDate dataFim,

        @NotNull(message = "Limite de vagas e obrigatorio.")
        @Positive(message = "Limite de vagas deve ser maior que zero.")
        Integer limiteVagas,

        Long professorId,
        Long tipoAvaliacaoId,
        List<Long> alunoIds
) {
}
