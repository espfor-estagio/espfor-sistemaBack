package com.espfor.demo.dto.dashboard;

import com.espfor.demo.model.enums.PerfilUsuario;
import java.util.Map;

public record CoordenadorDashboardResponse(
        long totalProjetos,
        long totalCursos,
        long cursosAtivos,
        long cursosComInscricoesAbertas,
        long totalTurmas,
        long turmasEmAndamento,
        long totalVagasCursos,
        long vagasPreenchidasCursos,
        long vagasDisponiveisCursos,
        double taxaOcupacaoCursosPercentual,
        long totalVagasTurmas,
        long totalAlunosEnturmados,
        long cadastrosPendentesTotal,
        Map<PerfilUsuario, Long> cadastrosPendentesPorPerfil,
        long documentosIdentificacaoPendentes,
        long inscricoesPendentes
) {
}
