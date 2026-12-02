package com.espfor.demo.controller;

import com.espfor.demo.dto.institucional.ParametroInstitucionalRequest;
import com.espfor.demo.dto.institucional.ParametroInstitucionalResponse;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.ParametroInstitucionalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@Tag(name = "Parametros Institucionais", description = "Identidade visual, assinatura do gestor e modelos base de cabecalho/rodape (HUadm-04)")
public class ParametroInstitucionalController {

    private final ParametroInstitucionalService service;

    @GetMapping("/api/parametros-institucionais")
    @Operation(summary = "Consultar parametros institucionais globais")
    public ResponseEntity<ParametroInstitucionalResponse> obter() {
        return ResponseEntity.ok(service.obter());
    }

    @GetMapping("/api/parametros-institucionais/logo")
    @Operation(summary = "Baixar imagem da logo oficial configurada")
    public ResponseEntity<Resource> baixarLogo() {
        ParametroInstitucionalService.ArquivoBinario arquivo = service.carregarLogo();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.contentType()))
                .body(arquivo.resource());
    }

    @GetMapping("/api/parametros-institucionais/assinatura")
    @Operation(summary = "Baixar imagem da assinatura do diretor/gestor")
    public ResponseEntity<Resource> baixarAssinatura() {
        ParametroInstitucionalService.ArquivoBinario arquivo = service.carregarAssinatura();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.contentType()))
                .body(arquivo.resource());
    }

    @PutMapping("/api/admin/parametros-institucionais")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar dados institucionais, diretor e modelos de cabecalho/rodape (HUadm-04)")
    public ResponseEntity<ParametroInstitucionalResponse> atualizar(
            @Valid @RequestBody ParametroInstitucionalRequest request
    ) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(service.atualizar(adminId, request));
    }

    @PostMapping(value = "/api/admin/parametros-institucionais/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Enviar ou substituir a logo oficial institucional (PNG, JPG ou WEBP)")
    public ResponseEntity<ParametroInstitucionalResponse> uploadLogo(@RequestParam("arquivo") MultipartFile arquivo) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(service.atualizarLogo(adminId, arquivo));
    }

    @PostMapping(value = "/api/admin/parametros-institucionais/assinatura", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Enviar ou substituir a imagem de assinatura do diretor/gestor (PNG, JPG ou WEBP)")
    public ResponseEntity<ParametroInstitucionalResponse> uploadAssinatura(@RequestParam("arquivo") MultipartFile arquivo) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(service.atualizarAssinatura(adminId, arquivo));
    }
}
