package com.espfor.demo.dto.documento;

import com.espfor.demo.model.ModeloDocumento;
import com.espfor.demo.model.enums.TipoModeloDocumento;
import java.time.LocalDateTime;

public record ModeloDocumentoResponse(
    Long id,
    String nome,
    TipoModeloDocumento tipo,
    String conteudoHtml,
    Boolean ativo,
    LocalDateTime atualizadoEm
) {
    public static ModeloDocumentoResponse fromEntity(ModeloDocumento m) {
        return new ModeloDocumentoResponse(
            m.getId(), m.getNome(), m.getTipo(), m.getConteudoHtml(), m.getAtivo(), m.getAtualizadoEm()
        );
    }
}