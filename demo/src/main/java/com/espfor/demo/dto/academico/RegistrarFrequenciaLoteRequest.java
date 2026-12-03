package com.espfor.demo.dto.academico;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDate;
import java.util.List;

public record RegistrarFrequenciaLoteRequest(
        LocalDate dataAula,

        @NotEmpty(message = "Informe ao menos um registro de frequencia.")
        @Valid
        List<FrequenciaItemRequest> registros
) {
}
