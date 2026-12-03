package com.espfor.demo.controller;

import com.espfor.demo.dto.turma.AlunoDisponivelTurmaResponse;
import com.espfor.demo.dto.turma.MatriculaTurmaResponse;
import com.espfor.demo.dto.turma.TurmaRequest;
import com.espfor.demo.dto.turma.TurmaResponse;
import com.espfor.demo.service.TurmaService;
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
@Tag(name = "Turmas e Enturmacao", description = "Criacao de turmas, visualizacao de alunos enturmados e alocacao manual (HUco-06, HUco-07, HUco-08, HUse-03)")
public class TurmaController {

    private final TurmaService turmaService;

    @GetMapping("/api/turmas")
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA', 'PROFESSOR')")
    @Operation(summary = "Listar turmas com filtro opcional por curso (HUco-07, HUse-03)")
    public ResponseEntity<List<TurmaResponse>> listar(@RequestParam(required = false) Long cursoId) {
        return ResponseEntity.ok(turmaService.listar(cursoId));
    }

    @GetMapping("/api/cursos/{cursoId}/turmas")
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA', 'PROFESSOR')")
    @Operation(summary = "Listar turmas de um curso especifico (HUco-07, HUse-03)")
    public ResponseEntity<List<TurmaResponse>> listarPorCurso(@PathVariable Long cursoId) {
        return ResponseEntity.ok(turmaService.listar(cursoId));
    }

    @GetMapping("/api/turmas/{id}")
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA', 'PROFESSOR')")
    @Operation(summary = "Buscar detalhes de uma turma com alunos enturmados (HUco-07, HUse-03)")
    public ResponseEntity<TurmaResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(turmaService.buscarPorId(id));
    }

    @GetMapping("/api/turmas/{turmaId}/alunos")
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA', 'PROFESSOR')")
    @Operation(summary = "Listar alunos matriculados em uma turma (HUco-07, HUse-03)")
    public ResponseEntity<List<MatriculaTurmaResponse>> listarAlunosDaTurma(@PathVariable Long turmaId) {
        return ResponseEntity.ok(turmaService.listarAlunosDaTurma(turmaId));
    }

    @GetMapping({
            "/api/cursos/{cursoId}/alunos-aprovados-disponiveis",
            "/api/cursos/{cursoId}/turmas/alunos-aprovados-disponiveis"
    })
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA')")
    @Operation(summary = "Listar alunos com inscricao aprovada ainda nao enturmados no curso (HUco-06)")
    public ResponseEntity<List<AlunoDisponivelTurmaResponse>> listarDisponiveisPorCurso(@PathVariable Long cursoId) {
        return ResponseEntity.ok(turmaService.listarAlunosAprovadosDisponiveis(cursoId));
    }

    @GetMapping("/api/turmas/alunos-aprovados-disponiveis")
    @PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA')")
    @Operation(summary = "Listar alunos aprovados disponiveis por cursoId (HUco-06)")
    public ResponseEntity<List<AlunoDisponivelTurmaResponse>> listarDisponiveisPorQuery(@RequestParam Long cursoId) {
        return ResponseEntity.ok(turmaService.listarAlunosAprovadosDisponiveis(cursoId));
    }

    @PostMapping("/api/cursos/{cursoId}/turmas")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Criar turma para um curso puxando candidatos aprovados disponiveis (HUco-06)")
    public ResponseEntity<TurmaResponse> criar(
            @PathVariable Long cursoId,
            @Valid @RequestBody TurmaRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(turmaService.criar(cursoId, request));
    }

    @PutMapping("/api/turmas/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Atualizar dados da turma (HUco-06)")
    public ResponseEntity<TurmaResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody TurmaRequest request
    ) {
        return ResponseEntity.ok(turmaService.atualizar(id, request));
    }

    @DeleteMapping("/api/turmas/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Excluir turma sem alunos matriculados")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        turmaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/turmas/{turmaId}/alunos/{alunoId}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Alocar manualmente um aluno aprovado na turma respeitando o limite de vagas (HUco-08)")
    public ResponseEntity<MatriculaTurmaResponse> adicionarAluno(
            @PathVariable Long turmaId,
            @PathVariable Long alunoId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(turmaService.adicionarAluno(turmaId, alunoId));
    }

    @DeleteMapping("/api/turmas/{turmaId}/alunos/{alunoId}")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Remover aluno da turma (HUco-08)")
    public ResponseEntity<Void> removerAluno(
            @PathVariable Long turmaId,
            @PathVariable Long alunoId
    ) {
        turmaService.removerAluno(turmaId, alunoId);
        return ResponseEntity.noContent().build();
    }
}
