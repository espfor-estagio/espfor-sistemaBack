package com.espfor.demo.dto.academico;

import com.espfor.demo.model.Nota;
import com.espfor.demo.model.enums.EscalaTipo;
import java.time.LocalDateTime;

public record NotaResponse(
        Long id,
        Long turmaId,
        Long alunoId,
        String alunoNome,
        String alunoCpf,
        Long tipoAvaliacaoId,
        String tipoAvaliacaoNome,
        EscalaTipo escalaTipo,
        String descricaoAvaliacao,
        Double valorNumerico,
        String conceito,
        String observacao,
        Long lancadoPorId,
        String lancadoPorNome,
        LocalDateTime lancadoEm,
        LocalDateTime atualizadoEm
) {
    public static NotaResponse fromEntity(Nota entity) {
        return new NotaResponse(
                entity.getId(),
                entity.getTurma().getId(),
                entity.getAluno().getId(),
                entity.getAluno().getNome(),
                entity.getAluno().getCpf(),
                entity.getTipoAvaliacao().getId(),
                entity.getTipoAvaliacao().getNome(),
                entity.getTipoAvaliacao().getEscalaTipo(),
                entity.getDescricaoAvaliacao(),
                entity.getValorNumerico(),
                entity.getConceito(),
                entity.getObservacao(),
                entity.getLancadoPor().getId(),
                entity.getLancadoPor().getNome(),
                entity.getLancadoEm(),
                entity.getAtualizadoEm()
        );
    }
}
