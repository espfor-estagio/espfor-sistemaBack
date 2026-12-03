package com.espfor.demo.dto.projeto;

import com.espfor.demo.model.Curso;
import java.time.LocalDate;

public record CursoResumoResponse(
        Long id,
        String nome,
        Integer cargaHoraria,
        Integer quantidadeVagas,
        LocalDate dataInicio,
        LocalDate dataFim,
        Boolean ativo
) {
    public static CursoResumoResponse fromEntity(Curso curso) {
        return new CursoResumoResponse(
                curso.getId(),
                curso.getNome(),
                curso.getCargaHoraria(),
                curso.getQuantidadeVagas(),
                curso.getDataInicio(),
                curso.getDataFim(),
                curso.getAtivo()
        );
    }
}
