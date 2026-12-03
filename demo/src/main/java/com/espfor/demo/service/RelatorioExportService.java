package com.espfor.demo.service;

import com.espfor.demo.dto.relatorio.RelatorioResponse;
import com.espfor.demo.model.enums.FormatoExportacao;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RelatorioExportService {

    private final PdfGeneratorService pdfGeneratorService;

    public record RelatorioBinario(byte[] conteudo, String contentType, String nomeArquivo) {
    }

    public RelatorioBinario exportar(RelatorioResponse relatorio, FormatoExportacao formato) {
        String slug = relatorio.tipo().name().toLowerCase(Locale.ROOT).replace('_', '-');
        return switch (formato) {
            case CSV -> new RelatorioBinario(
                    gerarCsv(relatorio),
                    "text/csv; charset=UTF-8",
                    "relatorio-" + slug + ".csv"
            );
            case PDF -> new RelatorioBinario(
                    gerarPdf(relatorio),
                    "application/pdf",
                    "relatorio-" + slug + ".pdf"
            );
        };
    }

    private byte[] gerarCsv(RelatorioResponse relatorio) {
        StringBuilder sb = new StringBuilder();
        // UTF-8 BOM para compatibilidade direta com Excel em Portugues
        sb.append('\uFEFF');

        List<String> colunas = relatorio.colunas();
        for (int i = 0; i < colunas.size(); i++) {
            if (i > 0) {
                sb.append(';');
            }
            sb.append(escapeCsv(colunas.get(i)));
        }
        sb.append("\r\n");

        for (Map<String, Object> row : relatorio.registros()) {
            for (int i = 0; i < colunas.size(); i++) {
                if (i > 0) {
                    sb.append(';');
                }
                Object val = row.get(colunas.get(i));
                sb.append(escapeCsv(val != null ? String.valueOf(val) : ""));
            }
            sb.append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] gerarPdf(RelatorioResponse relatorio) {
        StringBuilder html = new StringBuilder();
        html.append("<h2>").append(PdfGeneratorService.escapeXml(relatorio.titulo())).append("</h2>");
        html.append("<p class=\"meta\">Gerado em: ")
                .append(PdfGeneratorService.escapeXml(String.valueOf(relatorio.geradoEm())))
                .append(" | Total de registros: ")
                .append(relatorio.totalRegistros())
                .append("</p>");

        if (relatorio.filtrosAplicados() != null && !relatorio.filtrosAplicados().isEmpty()) {
            html.append("<p class=\"meta\"><strong>Filtros:</strong> ");
            int idx = 0;
            for (var entry : relatorio.filtrosAplicados().entrySet()) {
                if (idx++ > 0) {
                    html.append(" | ");
                }
                html.append(PdfGeneratorService.escapeXml(entry.getKey()))
                        .append("=")
                        .append(PdfGeneratorService.escapeXml(String.valueOf(entry.getValue())));
            }
            html.append("</p>");
        }

        if (relatorio.resumo() != null && !relatorio.resumo().isEmpty()) {
            html.append("<div class=\"resumo\"><strong>Resumo:</strong><br/>");
            int idx = 0;
            for (var entry : relatorio.resumo().entrySet()) {
                if (idx++ > 0) {
                    html.append(" | ");
                }
                html.append("<span>")
                        .append(PdfGeneratorService.escapeXml(entry.getKey()))
                        .append(": <strong>")
                        .append(PdfGeneratorService.escapeXml(String.valueOf(entry.getValue())))
                        .append("</strong></span>");
            }
            html.append("</div>");
        }

        html.append("<table><thead><tr>");
        for (String col : relatorio.colunas()) {
            html.append("<th>").append(PdfGeneratorService.escapeXml(col)).append("</th>");
        }
        html.append("</tr></thead><tbody>");

        if (relatorio.registros().isEmpty()) {
            html.append("<tr><td colspan=\"")
                    .append(Math.max(1, relatorio.colunas().size()))
                    .append("\">Nenhum registro encontrado para os filtros informados.</td></tr>");
        } else {
            for (Map<String, Object> row : relatorio.registros()) {
                html.append("<tr>");
                for (String col : relatorio.colunas()) {
                    Object val = row.get(col);
                    html.append("<td>")
                            .append(PdfGeneratorService.escapeXml(val != null ? String.valueOf(val) : "-"))
                            .append("</td>");
                }
                html.append("</tr>");
            }
        }
        html.append("</tbody></table>");

        return pdfGeneratorService.gerarPdfRelatorio(html.toString());
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(";") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
