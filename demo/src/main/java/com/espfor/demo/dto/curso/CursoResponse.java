package com.espfor.demo.dto.curso;

import com.espfor.demo.model.Curso;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CursoResponse(
        Long id,
        Long projetoId,
        String projetoNome,
        String nome,
        Integer cargaHoraria,
        Integer quantidadeVagas,
        long vagasOcupadas,
        long vagasDisponiveis,
        String descricaoCatalogo,
        LocalDate dataInicio,
        LocalDate dataFim,
        String diasHorarios,
        LocalDate inscricaoInicio,
        LocalDate inscricaoFim,
        boolean inscricoesAbertas,
        Boolean ativo,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static CursoResponse fromEntity(Curso curso, long vagasOcupadas) {
        long disponiveis = Math.max(0L, curso.getQuantidadeVagas() - vagasOcupadas);
        return new CursoResponse(
                curso.getId(),
                curso.getProjeto() != null ? curso.getProjeto().getId() : null,
                curso.getProjeto() != null ? curso.getProjeto().getNome() : null,
                curso.getNome(),
                curso.getCargaHoraria(),
                curso.getQuantidadeVagas(),
                vagasOcupadas,
                disponiveis,
                curso.getDescricaoCatalogo(),
                curso.getDataInicio(),
                curso.getDataFim(),
                curso.getDiasHorarios(),
                curso.getInscricaoInicio(),
                curso.getInscricaoFim(),
                curso.isInscricoesAbertasEm(LocalDate.now()),
                curso.getAtivo(),
                curso.getCriadoEm(),
                curso.getAtualizadoEm()
        );
    }
}
