package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.CertificadoPalestra;
import com.espfor.demo.model.enums.PapelCertificado;
import java.time.LocalDateTime;

public record CertificadoPalestraResponse(
    Long id,
    Long palestraId,
    String palestraTitulo,
    PapelCertificado papel,
    String codigoAutenticidade,
    LocalDateTime emitidoEm
) {
    public static CertificadoPalestraResponse fromEntity(CertificadoPalestra c) {
        return new CertificadoPalestraResponse(
            c.getId(), c.getPalestra().getId(), c.getPalestra().getTitulo(),
            c.getPapel(), c.getCodigoAutenticidade(), c.getEmitidoEm()
        );
    }
}