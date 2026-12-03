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
    private final ParametroInstitucionalRepository paramRepo;
    private final FileStorageService storageService;

    public String gerarESalvarPdf(String templateHtml, Map<String, String> dados, String subpasta, String nomeArquivo) {
        ParametroInstitucional p = paramRepo.findAll().stream().findFirst().orElse(new ParametroInstitucional());
        String html = templateHtml;

        Map<String, String> vars = new HashMap<>(dados);
        vars.putIfAbsent("INSTITUICAO", nvl(p.getNomeInstituicao()));
        vars.putIfAbsent("DIRETOR", nvl(p.getNomeDiretor()));
        vars.putIfAbsent("CARGO_DIRETOR", nvl(p.getCargoDiretor()));
        vars.putIfAbsent("CABECALHO", nvl(p.getTemplateCabecalho()));
        vars.putIfAbsent("RODAPE", nvl(p.getTemplateRodape()));
        vars.putIfAbsent("LOGO_URI", toFileUri(p.getLogoPath()));
        vars.putIfAbsent("ASSINATURA_URI", toFileUri(p.getAssinaturaPath()));

        for (var entry : vars.entrySet()) {
            html = html.replace("{{" + entry.getKey() + "}}", nvl(entry.getValue()));
        }

        String xhtml = """
            <!DOCTYPE html><html xmlns="http://www.w3.org/1999/xhtml"><head><meta charset="UTF-8"/>
            <style>body{font-family:sans-serif;margin:32px;} .header,.footer{text-align:center;}</style></head>
            <body><div class="header">%s</div>%s<div class="footer">%s</div></body></html>
            """.formatted(nvl(p.getTemplateCabecalho()), html, nvl(p.getTemplateRodape()));

        try (ByteArrayOutputStream os = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(xhtml, Path.of("storage").toUri().toString());
            builder.toStream(os);
            builder.run();
            return storageService.salvarBytes(os.toByteArray(), subpasta, nomeArquivo);
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao gerar PDF: " + e.getMessage(), e);
        }
    }

    private String toFileUri(String relPath) {
        return relPath == null || relPath.isBlank() ? "" : Path.of("storage", relPath).toAbsolutePath().toUri().toString();
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }
}