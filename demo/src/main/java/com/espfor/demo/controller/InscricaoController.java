package com.espfor.demo.controller;

import com.espfor.demo.dto.inscricao.InscricaoCursoResponse;
import com.espfor.demo.dto.inscricao.RecusarInscricaoRequest;
import com.espfor.demo.model.enums.StatusInscricaoCurso;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.InscricaoCursoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "Inscricoes em Cursos", description = "Solicitacao pelo aluno e analise pela secretaria respeitando vagas (HUal-04, HUse-02)")
public class InscricaoController {

    private final InscricaoCursoService inscricaoService;

    @PostMapping("/api/cursos/{id}/inscricoes")
    @PreAuthorize("hasRole('ALUNO')")
    @Operation(summary = "Solicitar inscricao em um curso com periodo aberto (HUal-04)")
    public ResponseEntity<InscricaoCursoResponse> solicitarInscricao(@PathVariable Long id) {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inscricaoService.solicitarInscricao(alunoId, id));
    }

    @GetMapping("/api/alunos/me/inscricoes")
    @PreAuthorize("hasRole('ALUNO')")
    @Operation(summary = "Listar minhas solicitacoes de inscricao em cursos (HUal-04)")
    public ResponseEntity<List<InscricaoCursoResponse>> listarMinhas() {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoService.listarMinhasInscricoes(alunoId));
    }

    @GetMapping("/api/inscricoes")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Listar inscricoes em cursos para analise da secretaria (HUse-02)")
    public ResponseEntity<List<InscricaoCursoResponse>> listarParaSecretaria(
            @RequestParam(required = false) Long cursoId,
            @RequestParam(required = false) StatusInscricaoCurso status
    ) {
        return ResponseEntity.ok(inscricaoService.listarParaSecretaria(cursoId, status));
    }

    @GetMapping("/api/inscricoes/{id}")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Consultar detalhes de uma inscricao em curso (HUse-02)")
    public ResponseEntity<InscricaoCursoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(inscricaoService.buscarPorId(id));
    }

    @PatchMapping("/api/inscricoes/{id}/aprovar")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Aprovar inscricao respeitando limite de vagas e regularidade documental (HUse-02)")
    public ResponseEntity<InscricaoCursoResponse> aprovar(@PathVariable Long id) {
        Long atorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoService.aprovar(atorId, id));
    }

    @PatchMapping("/api/inscricoes/{id}/recusar")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Recusar inscricao em curso com justificativa opcional (HUse-02)")
    public ResponseEntity<InscricaoCursoResponse> recusar(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RecusarInscricaoRequest request
    ) {
        Long atorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoService.recusar(atorId, id, request));
    }
}
