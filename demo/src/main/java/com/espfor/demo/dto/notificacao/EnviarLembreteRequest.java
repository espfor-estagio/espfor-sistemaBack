package com.espfor.demo.dto.notificacao;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record EnviarLembreteRequest(
    @NotBlank String titulo,
    @NotBlank String mensagem,
    String perfilAlvo,
    Long cursoId,
    Long turmaId,
    List<Long> destinatariosIds
) {}