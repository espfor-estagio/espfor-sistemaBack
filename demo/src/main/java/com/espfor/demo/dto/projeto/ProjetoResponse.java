package com.espfor.demo.dto.projeto;

import com.espfor.demo.model.Projeto;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ProjetoResponse(
        Long id,
        String nome,
        String responsavel,
        String descricao,
        LocalDate dataInicio,
        LocalDate dataFim,
        List<CursoResumoResponse> cursosVinculados,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static ProjetoResponse fromEntity(Projeto projeto) {
        List<CursoResumoResponse> cursos = projeto.getCursos() == null
                ? List.of()
                : projeto.getCursos().stream().map(CursoResumoResponse::fromEntity).toList();
        return new ProjetoResponse(
                projeto.getId(),
                projeto.getNome(),
                projeto.getResponsavel(),
                projeto.getDescricao(),
                projeto.getDataInicio(),
                projeto.getDataFim(),
                cursos,
                projeto.getCriadoEm(),
                projeto.getAtualizadoEm()
        );
    }
}
