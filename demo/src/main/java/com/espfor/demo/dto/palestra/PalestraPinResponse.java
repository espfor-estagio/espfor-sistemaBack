package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.Palestra;
import java.time.LocalDateTime;

public record PalestraPinResponse(
        Long palestraId,
        String titulo,
        String codigoPin,
        Boolean pinLiberado,
        LocalDateTime pinAtualizadoEm
) {
    public static PalestraPinResponse fromEntity(Palestra palestra) {
        return new PalestraPinResponse(
                palestra.getId(),
                palestra.getTitulo(),
                palestra.getCodigoPin(),
                palestra.getPinLiberado(),
                palestra.getPinAtualizadoEm()
        );
    }
}
