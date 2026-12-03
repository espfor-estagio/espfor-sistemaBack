package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.enums.StatusPalestra;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record PalestraRequest(
        @NotBlank(message = "Titulo da palestra e obrigatorio.")
        @Size(max = 200, message = "Titulo da palestra deve ter no maximo 200 caracteres.")
        String titulo,

        String descricao,

        @NotNull(message = "Data do evento e obrigatoria.")
        LocalDate dataEvento,

        @NotNull(message = "Horario de inicio e obrigatorio.")
        LocalTime horarioInicio,

        @NotNull(message = "Horario de termino e obrigatorio.")
        LocalTime horarioFim,

        @NotBlank(message = "Local ou link do evento e obrigatorio.")
        @Size(max = 255, message = "Local ou link deve ter no maximo 255 caracteres.")
        String localOuLink,

        @NotNull(message = "Limite de vagas e obrigatorio.")
        @Positive(message = "Limite de vagas deve ser maior que zero.")
        Integer limiteVagas,

        @NotNull(message = "Palestrante e obrigatorio.")
        Long palestranteId,

        StatusPalestra status
) {
}
