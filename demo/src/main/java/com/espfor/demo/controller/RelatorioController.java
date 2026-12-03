package com.espfor.demo.controller;

import com.espfor.demo.dto.relatorio.RelatorioResponse;
import com.espfor.demo.dto.relatorio.TipoRelatorioInfoResponse;
import com.espfor.demo.model.enums.FormatoExportacao;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.TipoRelatorio;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.RelatorioExportService;
import com.espfor.demo.service.RelatorioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/relatorios")
@PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA', 'ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Relatorios e Exportacao", description = "Relatorios gerenciais e administrativos filtrados por periodo com exportacao em JSON, CSV e PDF (HUco-11, HUse-07, HUadm-07)")
public class RelatorioController {

    private final RelatorioService relatorioService;
    private final RelatorioExportService relatorioExportService;

    @GetMapping("/tipos")
    @Operation(summary = "Listar tipos de relatorios permitidos para o perfil autenticado")
    public ResponseEntity<List<TipoRelatorioInfoResponse>> listarTipos() {
        PerfilUsuario perfil = SecurityUtils.getCurrentUser().getPerfil();
        return ResponseEntity.ok(relatorioService.listarTiposDisponiveis(perfil));
    }

    @GetMapping("/{tipo}")
    @Operation(summary = "Gerar relatorio estruturado em JSON com filtros por periodo e dimensoes (HUco-11, HUse-07, HUadm-07)")
    public ResponseEntity<RelatorioResponse> gerarJson(
            @PathVariable String tipo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) Long cursoId,
            @RequestParam(required = false) Long projetoId,
            @RequestParam(required = false) Long unidadeSaudeId,
            @RequestParam(required = false) String status
    ) {
        TipoRelatorio tipoRelatorio = TipoRelatorio.fromParam(tipo);
        PerfilUsuario perfil = SecurityUtils.getCurrentUser().getPerfil();
        RelatorioService.FiltroRelatorio filtro = montarFiltro(
                inicio, fim, dataInicio, dataFim, cursoId, projetoId, unidadeSaudeId, status
        );
        return ResponseEntity.ok(relatorioService.gerar(tipoRelatorio, perfil, filtro));
    }

    @GetMapping("/{tipo}/exportar")
    @Operation(summary = "Exportar relatorio filtrado em formato binario PDF ou CSV (HUco-11, HUse-07, HUadm-07)")
    public ResponseEntity<byte[]> exportar(
            @PathVariable String tipo,
            @RequestParam(defaultValue = "PDF") String formato,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) Long cursoId,
            @RequestParam(required = false) Long projetoId,
            @RequestParam(required = false) Long unidadeSaudeId,
            @RequestParam(required = false) String status
    ) {
        TipoRelatorio tipoRelatorio = TipoRelatorio.fromParam(tipo);
        FormatoExportacao formatoExportacao = FormatoExportacao.fromParam(formato);
        PerfilUsuario perfil = SecurityUtils.getCurrentUser().getPerfil();
        RelatorioService.FiltroRelatorio filtro = montarFiltro(
                inicio, fim, dataInicio, dataFim, cursoId, projetoId, unidadeSaudeId, status
        );

        RelatorioResponse relatorio = relatorioService.gerar(tipoRelatorio, perfil, filtro);
        RelatorioExportService.RelatorioBinario arquivo = relatorioExportService.exportar(relatorio, formatoExportacao);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(arquivo.nomeArquivo()).build().toString())
                .body(arquivo.conteudo());
    }

    private RelatorioService.FiltroRelatorio montarFiltro(
            LocalDate inicio,
            LocalDate fim,
            LocalDate dataInicio,
            LocalDate dataFim,
            Long cursoId,
            Long projetoId,
            Long unidadeSaudeId,
            String status
    ) {
        return new RelatorioService.FiltroRelatorio(
                inicio != null ? inicio : dataInicio,
                fim != null ? fim : dataFim,
                cursoId,
                projetoId,
                unidadeSaudeId,
                status
        );
    }
}
