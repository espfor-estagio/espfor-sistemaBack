package com.espfor.demo.dto.notificacao;

import java.util.List;

public record CentralNotificacoesResponse(
    long naoLidas,
    List<NotificacaoResponse> itens
) {}