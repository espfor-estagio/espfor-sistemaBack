package com.espfor.demo.dto.institucional;

import com.espfor.demo.model.ParametroInstitucional;
import java.time.LocalDateTime;

public record ParametroInstitucionalResponse(
        Long id,
        String nomeInstituicao,
        String siglaInstituicao,
        boolean possuiLogo,
        String logoUrl,
        String nomeDiretor,
        String cargoDiretor,
        boolean possuiAssinatura,
        String assinaturaUrl,
        String templateCabecalho,
        String templateRodape,
        LocalDateTime atualizadoEm
) {
    public static ParametroInstitucionalResponse fromEntity(ParametroInstitucional entity) {
        boolean temLogo = entity.getLogoPath() != null && !entity.getLogoPath().isBlank();
        boolean temAssinatura = entity.getAssinaturaPath() != null && !entity.getAssinaturaPath().isBlank();
        return new ParametroInstitucionalResponse(
                entity.getId(),
                entity.getNomeInstituicao(),
                entity.getSiglaInstituicao(),
                temLogo,
                temLogo ? "/api/parametros-institucionais/logo" : null,
                entity.getNomeDiretor(),
                entity.getCargoDiretor(),
                temAssinatura,
                temAssinatura ? "/api/parametros-institucionais/assinatura" : null,
                entity.getTemplateCabecalho(),
                entity.getTemplateRodape(),
                entity.getAtualizadoEm()
        );
    }
}
