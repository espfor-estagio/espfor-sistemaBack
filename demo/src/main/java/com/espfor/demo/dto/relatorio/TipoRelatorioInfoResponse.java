package com.espfor.demo.dto.relatorio;

import com.espfor.demo.model.enums.TipoRelatorio;

public record TipoRelatorioInfoResponse(
        TipoRelatorio codigo,
        String titulo,
        String descricao
) {
    public static TipoRelatorioInfoResponse fromEnum(TipoRelatorio tipo) {
        return new TipoRelatorioInfoResponse(tipo, tipo.getTitulo(), tipo.getDescricao());
    }
}
