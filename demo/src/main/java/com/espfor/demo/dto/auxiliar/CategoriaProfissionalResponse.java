package com.espfor.demo.dto.auxiliar;

import com.espfor.demo.model.CategoriaProfissional;
import java.time.LocalDateTime;

public record CategoriaProfissionalResponse(
        Long id,
        String nome,
        String descricao,
        boolean ativo,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static CategoriaProfissionalResponse fromEntity(CategoriaProfissional entity) {
        return new CategoriaProfissionalResponse(
                entity.getId(),
                entity.getNome(),
                entity.getDescricao(),
                Boolean.TRUE.equals(entity.getAtivo()),
                entity.getCriadoEm(),
                entity.getAtualizadoEm()
        );
    }
}
