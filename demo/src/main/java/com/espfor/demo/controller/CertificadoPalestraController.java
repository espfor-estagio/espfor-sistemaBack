package com.espfor.demo.controller;

import com.espfor.demo.dto.palestra.CertificadoPalestraResponse;
import com.espfor.demo.dto.palestra.EmitirCertificadosPalestraRequest;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.CertificadoPalestra;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.repository.UsuarioRepository;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.CertificadoPalestraService;
import com.espfor.demo.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Certificados de Palestras", description = "Emissao em lote para palestrante e alunos presentes e download em PDF (HUse-12, HUal-12, HUpa06)")
public class CertificadoPalestraController {

    private final CertificadoPalestraService service;
    private final FileStorageService storage;
    private final UsuarioRepository usuarioRepository;

    @PostMapping("/palestras/{id}/emitir-certificados")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Emitir certificados em PDF para palestrante e alunos com presenca confirmada (HUse-12)")
    public ResponseEntity<Map<String, Integer>> emitir(
            @PathVariable Long id,
            @RequestBody(required = false) EmitirCertificadosPalestraRequest req
    ) {
        Usuario secretaria = carregarUsuarioAutenticado();
        return ResponseEntity.ok(Map.of("certificadosEmitidos", service.emitirEmLote(id, req, secretaria)));
    }

    @GetMapping("/me/certificados-palestras")
    @PreAuthorize("hasAnyRole('ALUNO','PALESTRANTE')")
    @Operation(summary = "Listar meus certificados de palestras emitidos (HUal-12, HUpa06)")
    public ResponseEntity<List<CertificadoPalestraResponse>> meus() {
        Long userId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(service.listarMeus(userId));
    }

    @GetMapping("/me/certificados-palestras/{id}/download")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Baixar certificado de palestra em PDF (HUal-12, HUpa06)")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        Usuario usuario = carregarUsuarioAutenticado();
        CertificadoPalestra c = service.buscarParaDownload(id, usuario);
        Resource res = storage.carregarComoResource(c.getArquivoPdfPath());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("certificado-palestra-" + c.getId() + ".pdf").build().toString())
                .body(res);
    }

    private Usuario carregarUsuarioAutenticado() {
        Long userId = SecurityUtils.getCurrentUser().getId();
        return usuarioRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
    }
}
