package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.enums.StatusPalestra;
import java.time.LocalDate;
import java.time.LocalTime;

public record PalestraPalestranteResponse(
        Long id,
        String titulo,
        String descricao,
        LocalDate dataEvento,
        LocalTime horarioInicio,
        LocalTime horarioFim,
        String localOuLink,
        Integer limiteVagas,
        long totalInscritos,
        long totalPresentes,
        long vagasRestantes,
        StatusPalestra status,
        String bannerUrl,
        Boolean pinLiberado,
        long totalMateriais
) {
    public static PalestraPalestranteResponse fromEntity(
            Palestra palestra,
            long totalInscritos,
            long totalPresentes,
            long totalMateriais
    ) {
        long restantes = Math.max(0L, palestra.getLimiteVagas() - totalInscritos);
        String bannerUrl = (palestra.getBannerPath() != null && !palestra.getBannerPath().isBlank())
                ? "/api/palestras/" + palestra.getId() + "/banner"
                : null;
        return new PalestraPalestranteResponse(
                palestra.getId(),
                palestra.getTitulo(),
                palestra.getDescricao(),
                palestra.getDataEvento(),
                palestra.getHorarioInicio(),
                palestra.getHorarioFim(),
                palestra.getLocalOuLink(),
                palestra.getLimiteVagas(),
                totalInscritos,
                totalPresentes,
                restantes,
                palestra.getStatus(),
                bannerUrl,
                palestra.getPinLiberado(),
                totalMateriais
        );
    }
}
