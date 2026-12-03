package com.espfor.demo.dto.turma;

import com.espfor.demo.model.InscricaoCurso;
import java.time.LocalDateTime;

public record AlunoDisponivelTurmaResponse(
        Long alunoId,
        String nome,
        String email,
        String cpf,
        Long inscricaoId,
        LocalDateTime aprovadoEm
) {
    public static AlunoDisponivelTurmaResponse fromInscricao(InscricaoCurso inscricao) {
        return new AlunoDisponivelTurmaResponse(
                inscricao.getAluno().getId(),
                inscricao.getAluno().getNome(),
                inscricao.getAluno().getEmail(),
                inscricao.getAluno().getCpf(),
                inscricao.getId(),
                inscricao.getAnalisadoEm()
        );
    }
}
