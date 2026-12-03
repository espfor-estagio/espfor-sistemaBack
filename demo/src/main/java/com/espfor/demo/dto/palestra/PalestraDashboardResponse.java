package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.InscricaoPalestra;
import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.enums.StatusPalestra;
import com.espfor.demo.model.enums.StatusPresencaPalestra;
import java.time.LocalDate;
import java.time.LocalTime;

public record PalestraDashboardResponse(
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
        StatusPalestra status,
        Boolean pinLiberado,
        boolean inscrito,
        Long minhaInscricaoId,
        StatusPresencaPalestra meuStatusPresenca
) {
    public static PalestraDashboardResponse fromEntity(
            Palestra palestra,
            long vagasOcupadas,
            InscricaoPalestra minhaInscricao
    ) {
        long restantes = Math.max(0L, palestra.getLimiteVagas() - vagasOcupadas);
        String bannerUrl = (palestra.getBannerPath() != null && !palestra.getBannerPath().isBlank())
                ? "/api/palestras/" + palestra.getId() + "/banner"
                : null;
        return new PalestraDashboardResponse(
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
                palestra.getStatus(),
                palestra.getPinLiberado(),
                minhaInscricao != null,
                minhaInscricao != null ? minhaInscricao.getId() : null,
                minhaInscricao != null ? minhaInscricao.getStatusPresenca() : null
        );
    }
}
