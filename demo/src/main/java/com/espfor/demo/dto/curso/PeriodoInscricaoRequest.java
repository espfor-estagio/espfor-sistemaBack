package com.espfor.demo.dto.curso;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record PeriodoInscricaoRequest(
        @NotNull(message = "Data inicial de inscricao e obrigatoria.")
        LocalDate inscricaoInicio,

        @NotNull(message = "Data final de inscricao e obrigatoria.")
        LocalDate inscricaoFim,

        Boolean ativo
) {
}
