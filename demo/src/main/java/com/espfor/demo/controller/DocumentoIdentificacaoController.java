package com.espfor.demo.controller;

import com.espfor.demo.dto.documento.DocumentoIdentificacaoResponse;
import com.espfor.demo.dto.documento.RecusarDocumentoRequest;
import com.espfor.demo.model.enums.StatusDocumento;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.DocumentoIdentificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/documentos-identificacao")
@PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA')")
@RequiredArgsConstructor
@Tag(name = "Validacao Documental", description = "Analise, visualizacao e validacao/recusa de documentos dos alunos (HUco-10, HUse-04)")
public class DocumentoIdentificacaoController {

    private final DocumentoIdentificacaoService documentoService;

    @GetMapping
    @Operation(summary = "Listar documentos de identificacao para analise (filtros opcionais por status e alunoId)")
    public ResponseEntity<List<DocumentoIdentificacaoResponse>> listar(
            @RequestParam(required = false) StatusDocumento status,
            @RequestParam(required = false) Long alunoId
    ) {
        return ResponseEntity.ok(documentoService.listarParaAnalise(status, alunoId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar metadados de um documento de identificacao")
    public ResponseEntity<DocumentoIdentificacaoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(documentoService.buscarPorId(id));
    }

    @GetMapping("/{id}/arquivo")
    @Operation(summary = "Baixar ou visualizar arquivo do documento de identificacao")
    public ResponseEntity<Resource> baixarArquivo(@PathVariable Long id) {
        DocumentoIdentificacaoService.ArquivoDocumento arquivo = documentoService.carregarArquivoParaAnalise(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(arquivo.nomeOriginal()).build().toString())
                .body(arquivo.resource());
    }

    @PatchMapping("/{id}/validar")
    @Operation(summary = "Validar documento de identificacao do aluno (HUco-10, HUse-04)")
    public ResponseEntity<DocumentoIdentificacaoResponse> validar(@PathVariable Long id) {
        Long atorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(documentoService.validar(atorId, id));
    }

    @PatchMapping("/{id}/recusar")
    @Operation(summary = "Recusar documento de identificacao com justificativa obrigatoria (HUco-10, HUse-04)")
    public ResponseEntity<DocumentoIdentificacaoResponse> recusar(
            @PathVariable Long id,
            @Valid @RequestBody RecusarDocumentoRequest request
    ) {
        Long atorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(documentoService.recusar(atorId, id, request));
    }
}
