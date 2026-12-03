package com.espfor.demo.dto.turma;

import com.espfor.demo.model.MatriculaTurma;
import java.time.LocalDateTime;

public record MatriculaTurmaResponse(
        Long id,
        Long turmaId,
        Long alunoId,
        String alunoNome,
        String alunoEmail,
        String alunoCpf,
        Long inscricaoId,
        LocalDateTime matriculadoEm
) {
    public static MatriculaTurmaResponse fromEntity(MatriculaTurma matricula) {
        return new MatriculaTurmaResponse(
                matricula.getId(),
                matricula.getTurma().getId(),
                matricula.getAluno().getId(),
                matricula.getAluno().getNome(),
                matricula.getAluno().getEmail(),
                matricula.getAluno().getCpf(),
                matricula.getInscricao().getId(),
                matricula.getMatriculadoEm()
        );
    }
}
