package com.espfor.demo.dto.documento;

import jakarta.validation.constraints.NotNull;

public record AprovarSolicitacaoDocumentoRequest(
    @NotNull Long modeloId
) {}