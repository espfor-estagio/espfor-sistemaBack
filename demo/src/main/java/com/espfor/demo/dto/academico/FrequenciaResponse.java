package com.espfor.demo.dto.academico;

import com.espfor.demo.model.Frequencia;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record FrequenciaResponse(
        Long id,
        Long turmaId,
        Long alunoId,
        String alunoNome,
        String alunoCpf,
        LocalDate dataAula,
        boolean presente,
        String observacao,
        Long registradoPorId,
        String registradoPorNome,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static FrequenciaResponse fromEntity(Frequencia entity) {
        return new FrequenciaResponse(
                entity.getId(),
                entity.getTurma().getId(),
                entity.getAluno().getId(),
                entity.getAluno().getNome(),
                entity.getAluno().getCpf(),
                entity.getDataAula(),
                Boolean.TRUE.equals(entity.getPresente()),
                entity.getObservacao(),
                entity.getRegistradoPor().getId(),
                entity.getRegistradoPor().getNome(),
                entity.getCriadoEm(),
                entity.getAtualizadoEm()
        );
    }
}
