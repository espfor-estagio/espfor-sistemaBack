package com.espfor.demo.controller;

import com.espfor.demo.dto.palestra.PalestraPalestranteResponse;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.MaterialPalestraService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/palestrante")
@PreAuthorize("hasRole('PALESTRANTE')")
@RequiredArgsConstructor
@Tag(name = "Palestrante", description = "Painel do palestrante e consulta de agenda de palestras vinculadas (HUpa03)")
public class PalestranteController {

    private final MaterialPalestraService materialPalestraService;

    @GetMapping("/minhas-palestras")
    @Operation(summary = "Listar card Minhas Palestras com total de inscritos (HUpa03)")
    public ResponseEntity<List<PalestraPalestranteResponse>> listarMinhasPalestras() {
        Long palestranteId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(materialPalestraService.listarMinhasPalestras(palestranteId));
    }
}
