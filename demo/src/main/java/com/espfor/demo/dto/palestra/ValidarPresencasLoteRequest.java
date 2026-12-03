package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.enums.StatusPresencaPalestra;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ValidarPresencasLoteRequest(
        @NotEmpty(message = "Lista de presencas nao pode estar vazia.")
        @Valid
        List<Item> registros
) {
    public record Item(
            @NotNull(message = "ID da inscricao e obrigatorio.")
            Long inscricaoId,

            @NotNull(message = "Status de presenca e obrigatorio.")
            StatusPresencaPalestra statusPresenca
    ) {
    }
}
