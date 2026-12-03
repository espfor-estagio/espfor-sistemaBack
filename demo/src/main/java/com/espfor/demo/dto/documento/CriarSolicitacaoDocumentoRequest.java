package com.espfor.demo.dto.documento;

import com.espfor.demo.model.enums.TipoSolicitacaoDocumento;
import jakarta.validation.constraints.NotNull;

public record CriarSolicitacaoDocumentoRequest(
    @NotNull Long cursoId,
    Long turmaId,
    @NotNull TipoSolicitacaoDocumento tipo
) {}