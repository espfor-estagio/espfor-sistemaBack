package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.MaterialPalestra;
import java.time.LocalDateTime;

public record MaterialPalestraResponse(
        Long id,
        Long palestraId,
        String palestraTitulo,
        String titulo,
        String descricao,
        String nomeOriginal,
        String contentType,
        Long tamanhoBytes,
        Long enviadoPorId,
        String enviadoPorNome,
        LocalDateTime criadoEm,
        String downloadUrl
) {
    public static MaterialPalestraResponse fromEntity(MaterialPalestra material) {
        Long palestraId = material.getPalestra().getId();
        return new MaterialPalestraResponse(
                material.getId(),
                palestraId,
                material.getPalestra().getTitulo(),
                material.getTitulo(),
                material.getDescricao(),
                material.getNomeOriginal(),
                material.getContentType(),
                material.getTamanhoBytes(),
                material.getEnviadoPor() != null ? material.getEnviadoPor().getId() : null,
                material.getEnviadoPor() != null ? material.getEnviadoPor().getNome() : null,
                material.getCriadoEm(),
                "/api/palestras/" + palestraId + "/materiais/" + material.getId() + "/download"
        );
    }
}
