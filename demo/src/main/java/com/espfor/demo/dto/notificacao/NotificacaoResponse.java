package com.espfor.demo.dto.notificacao;

import com.espfor.demo.model.Notificacao;
import com.espfor.demo.model.enums.TipoNotificacao;
import java.time.LocalDateTime;

public record NotificacaoResponse(
    Long id,
    String titulo,
    String mensagem,
    TipoNotificacao tipo,
    Boolean lida,
    String anexoTipo,
    Long anexoReferenciaId,
    LocalDateTime criadoEm
) {
    public static NotificacaoResponse fromEntity(Notificacao n) {
        return new NotificacaoResponse(
            n.getId(), n.getTitulo(), n.getMensagem(), n.getTipo(),
            n.getLida(), n.getAnexoTipo(), n.getAnexoReferenciaId(), n.getCriadoEm()
        );
    }
}