package com.espfor.demo.controller;

import com.espfor.demo.dto.palestra.CertificadoPalestraResponse;
import com.espfor.demo.dto.palestra.EmitirCertificadosPalestraRequest;
import com.espfor.demo.model.CertificadoPalestra;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.service.CertificadoPalestraService;
import com.espfor.demo.service.FileStorageService;
import java.util.List;
import java.util.Map;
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
public class CertificadoPalestraController {
    private final CertificadoPalestraService service;
    private final FileStorageService storage;

    @PostMapping("/palestras/{id}/emitir-certificados")
    @PreAuthorize("hasRole('SECRETARIA')")
    public Map<String, Integer> emitir(@PathVariable Long id, @RequestBody(required = false) EmitirCertificadosPalestraRequest req, @AuthenticationPrincipal Usuario u) {
        return Map.of("certificadosEmitidos", service.emitirEmLote(id, req, u));
    }

    @GetMapping("/me/certificados-palestras")
    @PreAuthorize("hasAnyRole('ALUNO','PALESTRANTE')")
    public List<CertificadoPalestraResponse> meus(@AuthenticationPrincipal Usuario u) {
        return service.listarMeus(u.getId());
    }

    @GetMapping("/me/certificados-palestras/{id}/download")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> download(@PathVariable Long id, @AuthenticationPrincipal Usuario u) {
        CertificadoPalestra c = service.buscarParaDownload(id, u);
        Resource res = storage.carregarComoResource(c.getArquivoPdfPath());
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"certificado-palestra-" + c.getId() + ".pdf\"")
            .body(res);
    }
}