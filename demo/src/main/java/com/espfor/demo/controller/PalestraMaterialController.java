package com.espfor.demo.controller;

import com.espfor.demo.dto.palestra.MaterialPalestraResponse;
import com.espfor.demo.security.AuthenticatedUser;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.MaterialPalestraService;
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
@RequestMapping("/api/palestras/{id}/materiais")
@RequiredArgsConstructor
@Tag(name = "Palestras — Materiais e Slides", description = "Anexo, listagem, remocao e download de slides e materiais de palestras (HUpa04)")
public class PalestraMaterialController {

    private final MaterialPalestraService materialPalestraService;

    @GetMapping
    @PreAuthorize("hasAnyRole('PALESTRANTE', 'ALUNO', 'SECRETARIA')")
    @Operation(summary = "Listar materiais/slides da palestra (palestrante vinculado, aluno inscrito ou secretaria)")
    public ResponseEntity<List<MaterialPalestraResponse>> listar(@PathVariable Long id) {
        AuthenticatedUser ator = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(materialPalestraService.listarMateriais(ator, id));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('PALESTRANTE')")
    @Operation(summary = "Anexar material ou slide a uma palestra vinculada ao palestrante (HUpa04)")
    public ResponseEntity<MaterialPalestraResponse> anexar(
            @PathVariable Long id,
            @RequestParam("titulo") String titulo,
            @RequestParam(value = "descricao", required = false) String descricao,
            @RequestParam("arquivo") MultipartFile arquivo
    ) {
        Long palestranteId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(materialPalestraService.anexarMaterial(palestranteId, id, titulo, descricao, arquivo));
    }

    @GetMapping("/{materialId}/download")
    @PreAuthorize("hasAnyRole('PALESTRANTE', 'ALUNO', 'SECRETARIA')")
    @Operation(summary = "Baixar material ou slide da palestra (participante inscrito, palestrante ou secretaria)")
    public ResponseEntity<Resource> baixar(
            @PathVariable Long id,
            @PathVariable Long materialId
    ) {
        AuthenticatedUser ator = SecurityUtils.getCurrentUser();
        MaterialPalestraService.ArquivoMaterialPalestra arquivo =
                materialPalestraService.carregarArquivo(ator, id, materialId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(arquivo.nomeOriginal()).build().toString())
                .body(arquivo.resource());
    }

    @DeleteMapping("/{materialId}")
    @PreAuthorize("hasRole('PALESTRANTE')")
    @Operation(summary = "Remover material ou slide de uma palestra vinculada ao palestrante (HUpa04)")
    public ResponseEntity<Void> excluir(
            @PathVariable Long id,
            @PathVariable Long materialId
    ) {
        Long palestranteId = SecurityUtils.getCurrentUser().getId();
        materialPalestraService.excluirMaterial(palestranteId, id, materialId);
        return ResponseEntity.noContent().build();
    }
}
