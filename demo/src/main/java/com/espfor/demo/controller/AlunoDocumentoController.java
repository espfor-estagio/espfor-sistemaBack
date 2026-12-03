package com.espfor.demo.controller;

import com.espfor.demo.dto.documento.DocumentoIdentificacaoResponse;
import com.espfor.demo.model.enums.TipoDocumentoIdentificacao;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.DocumentoIdentificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/alunos/me/documentos")
@PreAuthorize("hasRole('ALUNO')")
@RequiredArgsConstructor
@Tag(name = "Documentos do Aluno", description = "Envio, reenvio e consulta de documentos de identificacao pelo aluno (HUal-03)")
public class AlunoDocumentoController {

    private final DocumentoIdentificacaoService documentoService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Enviar documento de identificacao (RG, CNH ou OUTRO) em PDF, PNG, JPG ou WEBP (HUal-03)")
    public ResponseEntity<DocumentoIdentificacaoResponse> enviar(
            @RequestParam("tipo") TipoDocumentoIdentificacao tipo,
            @RequestParam("arquivo") MultipartFile arquivo
    ) {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentoService.enviarDocumento(alunoId, tipo, arquivo));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Reenviar documento de identificacao recusado (HUal-03)")
    public ResponseEntity<DocumentoIdentificacaoResponse> reenviar(
            @PathVariable Long id,
            @RequestParam(value = "tipo", required = false) TipoDocumentoIdentificacao tipo,
            @RequestParam("arquivo") MultipartFile arquivo
    ) {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(documentoService.reenviarDocumentoRecusado(alunoId, id, tipo, arquivo));
    }

    @GetMapping
    @Operation(summary = "Listar meus documentos de identificacao enviados e seus status (HUal-03)")
    public ResponseEntity<List<DocumentoIdentificacaoResponse>> listarMeus() {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(documentoService.listarMeusDocumentos(alunoId));
    }

    @GetMapping("/{id}/arquivo")
    @Operation(summary = "Baixar arquivo de um documento de identificacao proprio")
    public ResponseEntity<Resource> baixarMeuArquivo(@PathVariable Long id) {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        DocumentoIdentificacaoService.ArquivoDocumento arquivo = documentoService.carregarMeuArquivo(alunoId, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(arquivo.nomeOriginal()).build().toString())
                .body(arquivo.resource());
    }
}
