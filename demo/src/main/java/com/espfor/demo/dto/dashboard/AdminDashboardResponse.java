package com.espfor.demo.dto.dashboard;

import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusPalestra;
import com.espfor.demo.model.enums.StatusUsuario;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record AdminDashboardResponse(
        LocalDate periodoInicio,
        LocalDate periodoFim,
        long totalUsuarios,
        Map<PerfilUsuario, Long> usuariosPorPerfil,
        Map<StatusUsuario, Long> usuariosPorStatus,
        long totalProjetos,
        long totalCursos,
        long cursosAtivos,
        long totalTurmas,
        long totalPalestras,
        Map<StatusPalestra, Long> palestrasPorStatus,
        long totalInscricoesCursos,
        long inscricoesCursosAprovadas,
        long totalMatriculasTurmas,
        long totalInscricoesPalestras,
        long totalPresentesPalestras,
        double taxaMediaPresencaCursosPercentual,
        double taxaMediaPresencaPalestrasPercentual,
        long totalCertificadosCursosEmitidos,
        long totalDeclaracoesCursosEmitidas,
        long totalCertificadosPalestrasEmitidos,
        long totalAlunosCertificadosUnicos,
        List<ComparativoMensalResponse> comparativoMensal
) {
}
