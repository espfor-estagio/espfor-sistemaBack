package com.espfor.demo.dto.relatorio;

import com.espfor.demo.model.enums.TipoRelatorio;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record RelatorioResponse(
        TipoRelatorio tipo,
        String titulo,
        String descricao,
        LocalDateTime geradoEm,
        Map<String, Object> filtrosAplicados,
        Map<String, Object> resumo,
        List<String> colunas,
        int totalRegistros,
        List<Map<String, Object>> registros
) {
}
