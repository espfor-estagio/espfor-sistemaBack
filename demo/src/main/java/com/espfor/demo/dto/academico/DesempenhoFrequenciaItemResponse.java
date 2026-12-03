package com.espfor.demo.dto.academico;

import com.espfor.demo.model.Frequencia;
import java.time.LocalDate;

public record DesempenhoFrequenciaItemResponse(
        LocalDate dataAula,
        boolean presente,
        String observacao
) {
    public static DesempenhoFrequenciaItemResponse fromEntity(Frequencia entity) {
        return new DesempenhoFrequenciaItemResponse(
                entity.getDataAula(),
                Boolean.TRUE.equals(entity.getPresente()),
                entity.getObservacao()
        );
    }
}
