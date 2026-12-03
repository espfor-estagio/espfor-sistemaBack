package com.espfor.demo.controller;

import com.espfor.demo.dto.documento.*;
import com.espfor.demo.model.SolicitacaoDocumento;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.service.FileStorageService;
import com.espfor.demo.service.SolicitacaoDocumentoService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SolicitacaoDocumentoController {
    private final SolicitacaoDocumentoService service;
    private final FileStorageService storage;

    @PostMapping("/alunos/me/solicitacoes-documentos")
    @PreAuthorize("hasRole('ALUNO')")
    public SolicitacaoDocumentoResponse solicitar(@RequestBody @Valid CriarSolicitacaoDocumentoRequest req, @AuthenticationPrincipal Usuario u) {
        return service.solicitar(req, u);
    }

    @GetMapping("/alunos/me/solicitacoes-documentos")
    @PreAuthorize("hasRole('ALUNO')")
    public List<SolicitacaoDocumentoResponse> minhas(@AuthenticationPrincipal Usuario u) {
        return service.listarDoAluno(u.getId());
    }

    @GetMapping("/solicitacoes-documentos")
    @PreAuthorize("hasRole('SECRETARIA')")
    public List<SolicitacaoDocumentoResponse> todas() {
        return service.listarTodas();
    }

    @PatchMapping("/solicitacoes-documentos/{id}/aprovar")
    @PreAuthorize("hasRole('SECRETARIA')")
    public SolicitacaoDocumentoResponse aprovar(@PathVariable Long id, @RequestBody @Valid AprovarSolicitacaoDocumentoRequest req, @AuthenticationPrincipal Usuario u) {
        return service.aprovar(id, req, u);
    }

    @PatchMapping("/solicitacoes-documentos/{id}/recusar")
    @PreAuthorize("hasRole('SECRETARIA')")
    public SolicitacaoDocumentoResponse recusar(@PathVariable Long id, @RequestBody @Valid RecusarSolicitacaoDocumentoRequest req, @AuthenticationPrincipal Usuario u) {
        return service.recusar(id, req, u);
    }

    @GetMapping("/alunos/me/solicitacoes-documentos/{id}/download")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> download(@PathVariable Long id, @AuthenticationPrincipal Usuario u) {
        SolicitacaoDocumento s = service.buscarParaDownload(id, u);
        Resource res = storage.carregarComoResource(s.getArquivoPdfPath());
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"documento-" + s.getId() + ".pdf\"")
            .body(res);
    }
}