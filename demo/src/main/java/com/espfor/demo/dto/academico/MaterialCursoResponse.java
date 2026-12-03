package com.espfor.demo.dto.academico;

import com.espfor.demo.model.MaterialCurso;
import java.time.LocalDateTime;

public record MaterialCursoResponse(
        Long id,
        Long cursoId,
        String cursoNome,
        Long turmaId,
        String turmaNome,
        String titulo,
        String descricao,
        String nomeOriginal,
        String contentType,
        Long tamanhoBytes,
        Long enviadoPorId,
        String enviadoPorNome,
        String downloadUrl,
        LocalDateTime criadoEm
) {
    public static MaterialCursoResponse fromEntity(MaterialCurso entity, String downloadUrl) {
        return new MaterialCursoResponse(
                entity.getId(),
                entity.getCurso().getId(),
                entity.getCurso().getNome(),
                entity.getTurma().getId(),
                entity.getTurma().getNome(),
                entity.getTitulo(),
                entity.getDescricao(),
                entity.getNomeOriginal(),
                entity.getContentType(),
                entity.getTamanhoBytes(),
                entity.getEnviadoPor().getId(),
                entity.getEnviadoPor().getNome(),
                downloadUrl,
                entity.getCriadoEm()
        );
    }
}
