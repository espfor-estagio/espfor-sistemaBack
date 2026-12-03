package com.espfor.demo.dto.inscricao;

import com.espfor.demo.model.InscricaoCurso;
import com.espfor.demo.model.enums.StatusInscricaoCurso;
import java.time.LocalDateTime;

public record InscricaoCursoResponse(
        Long id,
        Long cursoId,
        String cursoNome,
        Long projetoId,
        String projetoNome,
        Long alunoId,
        String alunoNome,
        String alunoEmail,
        String alunoCpf,
        boolean alunoDocumentoValidado,
        StatusInscricaoCurso status,
        String justificativaRecusa,
        Long analisadoPorId,
        String analisadoPorNome,
        LocalDateTime analisadoEm,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static InscricaoCursoResponse fromEntity(InscricaoCurso inscricao, boolean alunoDocumentoValidado) {
        return new InscricaoCursoResponse(
                inscricao.getId(),
                inscricao.getCurso().getId(),
                inscricao.getCurso().getNome(),
                inscricao.getCurso().getProjeto() != null ? inscricao.getCurso().getProjeto().getId() : null,
                inscricao.getCurso().getProjeto() != null ? inscricao.getCurso().getProjeto().getNome() : null,
                inscricao.getAluno().getId(),
                inscricao.getAluno().getNome(),
                inscricao.getAluno().getEmail(),
                inscricao.getAluno().getCpf(),
                alunoDocumentoValidado,
                inscricao.getStatus(),
                inscricao.getJustificativaRecusa(),
                inscricao.getAnalisadoPor() != null ? inscricao.getAnalisadoPor().getId() : null,
                inscricao.getAnalisadoPor() != null ? inscricao.getAnalisadoPor().getNome() : null,
                inscricao.getAnalisadoEm(),
                inscricao.getCriadoEm(),
                inscricao.getAtualizadoEm()
        );
    }
}
