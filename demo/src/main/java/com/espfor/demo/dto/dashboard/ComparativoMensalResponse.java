package com.espfor.demo.dto.dashboard;

public record ComparativoMensalResponse(
        String mes,
        long inscricoesCursos,
        long matriculasTurmas,
        long palestrasRealizadas,
        long certificadosCursosEmitidos,
        long certificadosPalestrasEmitidos
) {
}
