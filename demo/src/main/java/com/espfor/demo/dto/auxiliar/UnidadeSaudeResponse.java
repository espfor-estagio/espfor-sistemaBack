package com.espfor.demo.dto.auxiliar;

import com.espfor.demo.model.UnidadeSaude;
import java.time.LocalDateTime;

public record UnidadeSaudeResponse(
        Long id,
        String nome,
        String sigla,
        String endereco,
        boolean ativo,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static UnidadeSaudeResponse fromEntity(UnidadeSaude entity) {
        return new UnidadeSaudeResponse(
                entity.getId(),
                entity.getNome(),
                entity.getSigla(),
                entity.getEndereco(),
                Boolean.TRUE.equals(entity.getAtivo()),
                entity.getCriadoEm(),
                entity.getAtualizadoEm()
        );
    }
}
