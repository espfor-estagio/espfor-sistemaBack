package com.espfor.demo.controller;

import com.espfor.demo.dto.palestra.DadosInscricaoRapidaResponse;
import com.espfor.demo.dto.palestra.InscricaoPalestraResponse;
import com.espfor.demo.dto.palestra.PalestraDashboardResponse;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.InscricaoPalestraService;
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
@RequestMapping("/api/alunos/me")
@PreAuthorize("hasRole('ALUNO')")
@RequiredArgsConstructor
@Tag(name = "Aluno — Palestras", description = "Dashboard de palestras abertas, pre-carregamento de inscricao rapida e historico de inscricoes (HUal-09, HUal-10)")
public class AlunoPalestraController {

    private final InscricaoPalestraService inscricaoPalestraService;

    @GetMapping("/dashboard/palestras-abertas")
    @Operation(summary = "Listar mini banners de palestras abertas e vigentes para o dashboard do aluno (HUal-09)")
    public ResponseEntity<List<PalestraDashboardResponse>> listarPalestrasAbertasDashboard() {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoPalestraService.listarPalestrasAbertasDashboard(alunoId));
    }

    @GetMapping("/dados-inscricao-rapida")
    @Operation(summary = "Obter dados pre-carregados do aluno para o modal de inscricao rapida em palestra (HUal-10)")
    public ResponseEntity<DadosInscricaoRapidaResponse> obterDadosInscricaoRapida() {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoPalestraService.obterDadosInscricaoRapida(alunoId));
    }

    @GetMapping("/inscricoes-palestras")
    @Operation(summary = "Listar minhas inscricoes em palestras e status de presenca")
    public ResponseEntity<List<InscricaoPalestraResponse>> listarMinhasInscricoes() {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoPalestraService.listarMinhasInscricoes(alunoId));
    }
}
