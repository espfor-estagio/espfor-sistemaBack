package com.espfor.demo.dto.documento;

import jakarta.validation.constraints.NotBlank;

public record RecusarSolicitacaoDocumentoRequest(
    @NotBlank String justificativaRecusa
) {}