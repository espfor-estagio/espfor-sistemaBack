package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.enums.StatusPresencaPalestra;
import jakarta.validation.constraints.NotNull;

public record ValidarPresencaManualRequest(
        @NotNull(message = "Status de presenca e obrigatorio.")
        StatusPresencaPalestra statusPresenca
) {
}
