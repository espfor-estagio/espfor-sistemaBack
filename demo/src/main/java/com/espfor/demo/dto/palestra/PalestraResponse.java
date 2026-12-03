package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.enums.StatusPalestra;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record PalestraResponse(
        Long id,
        String titulo,
        String descricao,
        LocalDate dataEvento,
        LocalTime horarioInicio,
        LocalTime horarioFim,
        String localOuLink,
        Integer limiteVagas,
        long vagasOcupadas,
        long vagasRestantes,
        String bannerUrl,
        Long palestranteId,
        String palestranteNome,
        String palestranteEmail,
        StatusPalestra status,
        String codigoPin,
        Boolean pinLiberado,
        LocalDateTime pinAtualizadoEm,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static PalestraResponse fromEntity(Palestra palestra, long vagasOcupadas, boolean incluirPin) {
        long restantes = Math.max(0L, palestra.getLimiteVagas() - vagasOcupadas);
        String bannerUrl = (palestra.getBannerPath() != null && !palestra.getBannerPath().isBlank())
                ? "/api/palestras/" + palestra.getId() + "/banner"
                : null;
        return new PalestraResponse(
                palestra.getId(),
                palestra.getTitulo(),
                palestra.getDescricao(),
                palestra.getDataEvento(),
                palestra.getHorarioInicio(),
                palestra.getHorarioFim(),
                palestra.getLocalOuLink(),
                palestra.getLimiteVagas(),
                vagasOcupadas,
                restantes,
                bannerUrl,
                palestra.getPalestrante() != null ? palestra.getPalestrante().getId() : null,
                palestra.getPalestrante() != null ? palestra.getPalestrante().getNome() : null,
                palestra.getPalestrante() != null ? palestra.getPalestrante().getEmail() : null,
                palestra.getStatus(),
                incluirPin ? palestra.getCodigoPin() : null,
                palestra.getPinLiberado(),
                incluirPin ? palestra.getPinAtualizadoEm() : null,
                palestra.getCriadoEm(),
                palestra.getAtualizadoEm()
        );
    }
}
