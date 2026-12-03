package com.espfor.demo.controller;

import com.espfor.demo.dto.projeto.ProjetoRequest;
import com.espfor.demo.dto.projeto.ProjetoResponse;
import com.espfor.demo.service.ProjetoService;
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
@RequestMapping("/api/projetos")
@RequiredArgsConstructor
@Tag(name = "Projetos", description = "Cadastro, edicao, consulta e vinculo de cursos a projetos pedagogicos (HUco-02, HUco-03, HUse-01)")
public class ProjetoController {

    private final ProjetoService projetoService;

    @GetMapping
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA')")
    @Operation(summary = "Listar projetos pedagogicos com cursos vinculados (HUco-02, HUse-01)")
    public ResponseEntity<List<ProjetoResponse>> listar() {
        return ResponseEntity.ok(projetoService.listar());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA')")
    @Operation(summary = "Buscar projeto por ID com cursos vinculados (HUco-02, HUse-01)")
    public ResponseEntity<ProjetoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(projetoService.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Cadastrar novo projeto pedagogico (HUco-02)")
    public ResponseEntity<ProjetoResponse> criar(@Valid @RequestBody ProjetoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projetoService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Atualizar projeto pedagogico e cursos vinculados (HUco-02)")
    public ResponseEntity<ProjetoResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody ProjetoRequest request
    ) {
        return ResponseEntity.ok(projetoService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Excluir projeto pedagogico (desvinculando cursos)")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        projetoService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cursos/{cursoId}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Vincular curso existente ao projeto (HUco-03)")
    public ResponseEntity<ProjetoResponse> vincularCurso(
            @PathVariable Long id,
            @PathVariable Long cursoId
    ) {
        return ResponseEntity.ok(projetoService.vincularCurso(id, cursoId));
    }

    @DeleteMapping("/{id}/cursos/{cursoId}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Desvincular curso do projeto (HUco-03)")
    public ResponseEntity<Void> desvincularCurso(
            @PathVariable Long id,
            @PathVariable Long cursoId
    ) {
        projetoService.desvincularCurso(id, cursoId);
        return ResponseEntity.noContent().build();
    }
}
