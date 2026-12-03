package com.espfor.demo.dto.turma;

import com.espfor.demo.model.Turma;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record TurmaResponse(
        Long id,
        Long cursoId,
        String cursoNome,
        Long professorId,
        String professorNome,
        Long tipoAvaliacaoId,
        String tipoAvaliacaoNome,
        String nome,
        String diasSemana,
        String horarios,
        String salaAmbiente,
        LocalDate dataInicio,
        LocalDate dataFim,
        Integer limiteVagas,
        long vagasOcupadas,
        long vagasDisponiveis,
        List<MatriculaTurmaResponse> alunosMatriculados,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static TurmaResponse fromEntity(Turma turma, List<MatriculaTurmaResponse> alunos) {
        long ocupadas = alunos.size();
        long disponiveis = Math.max(0L, turma.getLimiteVagas() - ocupadas);
        return new TurmaResponse(
                turma.getId(),
                turma.getCurso().getId(),
                turma.getCurso().getNome(),
                turma.getProfessor() != null ? turma.getProfessor().getId() : null,
                turma.getProfessor() != null ? turma.getProfessor().getNome() : null,
                turma.getTipoAvaliacao() != null ? turma.getTipoAvaliacao().getId() : null,
                turma.getTipoAvaliacao() != null ? turma.getTipoAvaliacao().getNome() : null,
                turma.getNome(),
                turma.getDiasSemana(),
                turma.getHorarios(),
                turma.getSalaAmbiente(),
                turma.getDataInicio(),
                turma.getDataFim(),
                turma.getLimiteVagas(),
                ocupadas,
                disponiveis,
                alunos,
                turma.getCriadoEm(),
                turma.getAtualizadoEm()
        );
    }
}
