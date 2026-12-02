package com.espfor.demo.dto.auxiliar;

import com.espfor.demo.model.TipoAvaliacao;
import com.espfor.demo.model.enums.EscalaTipo;
import java.time.LocalDateTime;

public record TipoAvaliacaoResponse(
        Long id,
        String nome,
        String descricao,
        EscalaTipo escalaTipo,
        Double valorMinimo,
        Double valorMaximo,
        boolean ativo,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static TipoAvaliacaoResponse fromEntity(TipoAvaliacao entity) {
        return new TipoAvaliacaoResponse(
                entity.getId(),
                entity.getNome(),
                entity.getDescricao(),
                entity.getEscalaTipo(),
                entity.getValorMinimo(),
                entity.getValorMaximo(),
                Boolean.TRUE.equals(entity.getAtivo()),
                entity.getCriadoEm(),
                entity.getAtualizadoEm()
        );
    }
}
