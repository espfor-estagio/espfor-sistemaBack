package com.espfor.demo.dto.palestra;

public record EmitirCertificadosPalestraRequest(
    Long modeloAlunoId,
    Long modeloPalestranteId
) {}