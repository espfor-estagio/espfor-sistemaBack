package com.espfor.demo.dto.documento;

import com.espfor.demo.model.enums.TipoModeloDocumento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ModeloDocumentoRequest(
    @NotBlank String nome,
    @NotNull TipoModeloDocumento tipo,
    @NotBlank String conteudoHtml,
    Boolean ativo
) {}