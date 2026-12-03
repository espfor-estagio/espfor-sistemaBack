package com.espfor.demo.controller;

import com.espfor.demo.dto.auxiliar.AlterarAtivoRequest;
import com.espfor.demo.dto.curso.CursoRequest;
import com.espfor.demo.dto.curso.CursoResponse;
import com.espfor.demo.dto.curso.PeriodoInscricaoRequest;
import com.espfor.demo.security.AuthenticatedUser;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.CursoService;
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
@RequestMapping("/api/cursos")
@RequiredArgsConstructor
@Tag(name = "Cursos", description = "Cadastro, catalogo, gestao de vagas e periodo de inscricao de cursos (HUco-04, HUco-05, HUse-01)")
public class CursoController {

    private final CursoService cursoService;

    @GetMapping
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA', 'ALUNO', 'PROFESSOR')")
    @Operation(summary = "Listar cursos (catalogo para alunos e gestao para coordenador/secretaria)")
    public ResponseEntity<List<CursoResponse>> listar(
            @RequestParam(required = false) Long projetoId,
            @RequestParam(required = false) Boolean apenasAtivos,
            @RequestParam(required = false) Boolean apenasInscricoesAbertas
    ) {
        AuthenticatedUser ator = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(cursoService.listar(ator, projetoId, apenasAtivos, apenasInscricoesAbertas));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA', 'ALUNO', 'PROFESSOR')")
    @Operation(summary = "Buscar detalhes de um curso por ID")
    public ResponseEntity<CursoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(cursoService.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Cadastrar novo curso (HUco-04)")
    public ResponseEntity<CursoResponse> criar(@Valid @RequestBody CursoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cursoService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Atualizar informacoes do curso (HUco-05)")
    public ResponseEntity<CursoResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody CursoRequest request
    ) {
        return ResponseEntity.ok(cursoService.atualizar(id, request));
    }

    @PatchMapping("/{id}/periodo-inscricao")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Definir ou atualizar periodo de inscricao do curso (HUco-05)")
    public ResponseEntity<CursoResponse> atualizarPeriodoInscricao(
            @PathVariable Long id,
            @Valid @RequestBody PeriodoInscricaoRequest request
    ) {
        return ResponseEntity.ok(cursoService.atualizarPeriodoInscricao(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Ativar ou desativar curso (HUco-05)")
    public ResponseEntity<CursoResponse> alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AlterarAtivoRequest request
    ) {
        return ResponseEntity.ok(cursoService.alterarStatus(id, request.ativo()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Excluir curso sem inscricoes ou turmas vinculadas")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        cursoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
