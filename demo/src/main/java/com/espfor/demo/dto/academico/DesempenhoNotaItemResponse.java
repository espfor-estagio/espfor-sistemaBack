package com.espfor.demo.dto.academico;

import com.espfor.demo.model.Nota;
import java.time.LocalDateTime;

public record DesempenhoNotaItemResponse(
        Long id,
        String descricaoAvaliacao,
        Double valorNumerico,
        String conceito,
        String observacao,
        LocalDateTime lancadoEm
) {
    public static DesempenhoNotaItemResponse fromEntity(Nota entity) {
        return new DesempenhoNotaItemResponse(
                entity.getId(),
                entity.getDescricaoAvaliacao(),
                entity.getValorNumerico(),
                entity.getConceito(),
                entity.getObservacao(),
                entity.getLancadoEm()
        );
    }
}
