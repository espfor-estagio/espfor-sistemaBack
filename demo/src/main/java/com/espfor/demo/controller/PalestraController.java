package com.espfor.demo.controller;

import com.espfor.demo.dto.palestra.AlterarStatusPalestraRequest;
import com.espfor.demo.dto.palestra.PalestraRequest;
import com.espfor.demo.dto.palestra.PalestraResponse;
import com.espfor.demo.dto.palestra.PalestranteResumoResponse;
import com.espfor.demo.model.enums.StatusPalestra;
import com.espfor.demo.security.AuthenticatedUser;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.PalestraService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/palestras")
@RequiredArgsConstructor
@Tag(name = "Palestras", description = "Cadastro, gestao de eventos cientificos e banners (HUse-09)")
public class PalestraController {

    private final PalestraService palestraService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Listar palestras (leitura filtrada conforme perfil)")
    public ResponseEntity<List<PalestraResponse>> listar(@RequestParam(required = false) StatusPalestra status) {
        AuthenticatedUser ator = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(palestraService.listar(ator, status));
    }

    @GetMapping("/palestrantes")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Listar palestrantes ativos disponiveis para vinculo em palestras (HUse-09)")
    public ResponseEntity<List<PalestranteResumoResponse>> listarPalestrantesAtivos() {
        return ResponseEntity.ok(palestraService.listarPalestrantesAtivos());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Buscar detalhes de uma palestra por ID")
    public ResponseEntity<PalestraResponse> buscarPorId(@PathVariable Long id) {
        AuthenticatedUser ator = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(palestraService.buscarPorId(ator, id));
    }

    @PostMapping
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Cadastrar nova palestra vinculando palestrante ativo (HUse-09)")
    public ResponseEntity<PalestraResponse> criar(@Valid @RequestBody PalestraRequest request) {
        Long secretariaId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(palestraService.criar(secretariaId, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Atualizar dados de uma palestra (HUse-09)")
    public ResponseEntity<PalestraResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody PalestraRequest request
    ) {
        Long secretariaId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(palestraService.atualizar(secretariaId, id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Alterar status da palestra (RASCUNHO, ABERTA, EM_ANDAMENTO, ENCERRADA, CANCELADA)")
    public ResponseEntity<PalestraResponse> alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AlterarStatusPalestraRequest request
    ) {
        Long secretariaId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(palestraService.alterarStatus(secretariaId, id, request.status()));
    }

    @PostMapping(value = "/{id}/banner", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Enviar ou substituir banner da palestra (PNG, JPG ou WEBP)")
    public ResponseEntity<PalestraResponse> uploadBanner(
            @PathVariable Long id,
            @RequestParam("arquivo") MultipartFile arquivo
    ) {
        return ResponseEntity.ok(palestraService.atualizarBanner(id, arquivo));
    }

    @GetMapping("/{id}/banner")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Baixar imagem do banner da palestra")
    public ResponseEntity<Resource> baixarBanner(@PathVariable Long id) {
        AuthenticatedUser ator = SecurityUtils.getCurrentUser();
        PalestraService.BannerBinario banner = palestraService.carregarBanner(ator, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(banner.contentType()))
                .body(banner.resource());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Excluir palestra sem inscricoes ou materiais vinculados")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        palestraService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
