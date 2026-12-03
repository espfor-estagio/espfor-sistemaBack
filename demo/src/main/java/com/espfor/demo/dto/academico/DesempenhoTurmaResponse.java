package com.espfor.demo.dto.academico;

import com.espfor.demo.model.enums.EscalaTipo;
import java.time.LocalDate;
import java.util.List;

public record DesempenhoTurmaResponse(
        Long cursoId,
        String cursoNome,
        Integer cargaHoraria,
        Long turmaId,
        String turmaNome,
        String professorNome,
        LocalDate dataInicio,
        LocalDate dataFim,
        boolean emAndamento,
        Long tipoAvaliacaoId,
        String tipoAvaliacaoNome,
        EscalaTipo escalaTipo,
        int totalAulasRegistradas,
        int totalPresencas,
        int totalFaltas,
        double percentualFrequencia,
        Double mediaNumerica,
        List<DesempenhoFrequenciaItemResponse> frequencias,
        List<DesempenhoNotaItemResponse> notas
) {
}
