package com.espfor.demo.service;

import com.espfor.demo.model.ParametroInstitucional;
import com.espfor.demo.repository.ParametroInstitucionalRepository;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PdfGeneratorService {

    private static final String BASE_STYLE = """
            body { font-family: sans-serif; margin: 28px; color: #1f2937; font-size: 12px; }
            .header, .footer { text-align: center; }
            .header { border-bottom: 1px solid #d1d5db; padding-bottom: 10px; margin-bottom: 18px; }
            .footer { border-top: 1px solid #d1d5db; padding-top: 8px; margin-top: 22px; font-size: 10px; color: #6b7280; }
            h1, h2, h3 { color: #111827; margin: 6px 0; }
            table { width: 100%; border-collapse: collapse; margin-top: 12px; font-size: 10px; }
            th, td { border: 1px solid #d1d5db; padding: 6px 8px; text-align: left; word-wrap: break-word; }
            th { background-color: #f3f4f6; font-weight: bold; }
            .meta { font-size: 11px; color: #4b5563; margin-bottom: 10px; }
            .resumo { background-color: #f9fafb; border: 1px solid #e5e7eb; padding: 10px; margin-bottom: 14px; }
            """;

    private final ParametroInstitucionalRepository paramRepo;
    private final FileStorageService storageService;

    public String gerarESalvarPdf(String templateHtml, Map<String, String> dados, String subpasta, String nomeArquivo) {
        byte[] pdfBytes = gerarPdfComTemplate(templateHtml, dados);
        return storageService.salvarBytes(pdfBytes, subpasta, nomeArquivo);
    }

    public byte[] gerarPdfComTemplate(String templateHtml, Map<String, String> dados) {
        ParametroInstitucional p = paramRepo.findFirstByOrderByIdAsc().orElse(new ParametroInstitucional());

        Map<String, String> vars = montarVariaveisInstitucionais(p, dados);
        String cabecalho = substituirPlaceholders(nvl(p.getTemplateCabecalho()), vars);
        String rodape = substituirPlaceholders(nvl(p.getTemplateRodape()), vars);
        String corpo = substituirPlaceholders(nvl(templateHtml), vars);

        String xhtml = """
                <!DOCTYPE html>
                <html xmlns="http://www.w3.org/1999/xhtml">
                <head>
                  <meta charset="UTF-8"/>
                  <style>%s</style>
                </head>
                <body>
                  <div class="header">%s</div>
                  <div class="content">%s</div>
                  <div class="footer">%s</div>
                </body>
                </html>
                """.formatted(BASE_STYLE, cabecalho, corpo, rodape);

        return renderizarXhtmlParaPdf(xhtml);
    }

    public byte[] gerarPdfRelatorio(String corpoXhtml) {
        return gerarPdfComTemplate(corpoXhtml, Map.of());
    }

    public static String escapeXml(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private Map<String, String> montarVariaveisInstitucionais(ParametroInstitucional p, Map<String, String> dados) {
        Map<String, String> vars = new HashMap<>();
        if (dados != null) {
            for (var entry : dados.entrySet()) {
                vars.put(entry.getKey(), escapeXml(nvl(entry.getValue())));
            }
        }
        String nomeInst = escapeXml(nvl(p.getNomeInstituicao()));
        vars.putIfAbsent("NOME_INSTITUICAO", nomeInst);
        vars.putIfAbsent("INSTITUICAO", nomeInst);
        vars.putIfAbsent("SIGLA_INSTITUICAO", escapeXml(nvl(p.getSiglaInstituicao())));
        vars.putIfAbsent("DIRETOR", escapeXml(nvl(p.getNomeDiretor())));
        vars.putIfAbsent("CARGO_DIRETOR", escapeXml(nvl(p.getCargoDiretor())));
        vars.putIfAbsent("LOGO_URI", toFileUri(p.getLogoPath()));
        vars.putIfAbsent("LOGO", toFileUri(p.getLogoPath()));
        vars.putIfAbsent("ASSINATURA_URI", toFileUri(p.getAssinaturaPath()));
        vars.putIfAbsent("CABECALHO", nvl(p.getTemplateCabecalho()));
        vars.putIfAbsent("RODAPE", nvl(p.getTemplateRodape()));
        return vars;
    }

    private String substituirPlaceholders(String html, Map<String, String> vars) {
        String resultado = html;
        for (var entry : vars.entrySet()) {
            resultado = resultado.replace("{{" + entry.getKey() + "}}", nvl(entry.getValue()));
        }
        return resultado;
    }

    private byte[] renderizarXhtmlParaPdf(String xhtml) {
        try (ByteArrayOutputStream os = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(xhtml, storageService.getRootLocation().toUri().toString());
            builder.toStream(os);
            builder.run();
            return os.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao gerar PDF: " + e.getMessage(), e);
        }
    }

    private String toFileUri(String relPath) {
        if (relPath == null || relPath.isBlank()) {
            return "";
        }
        Path resolved = storageService.getRootLocation().resolve(relPath).normalize();
        return resolved.toUri().toString();
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }
}
