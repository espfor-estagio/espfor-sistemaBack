package com.espfor.demo.controller;

import com.espfor.demo.dto.academico.AtualizarNotaRequest;
import com.espfor.demo.dto.academico.FrequenciaResponse;
import com.espfor.demo.dto.academico.LancarNotaRequest;
import com.espfor.demo.dto.academico.NotaResponse;
import com.espfor.demo.dto.academico.RegistrarFrequenciaLoteRequest;
import com.espfor.demo.dto.turma.TurmaResponse;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.FrequenciaService;
import com.espfor.demo.service.NotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/professor/turmas")
@PreAuthorize("hasRole('PROFESSOR')")
@RequiredArgsConstructor
@Tag(name = "Professor — Execucao Academica", description = "Registro de frequencias, lancamento de notas e materiais didaticos (HUpr-01, HUpr-02, HUpr-03)")
public class ProfessorAcademicoController {

    private final FrequenciaService frequenciaService;
    private final NotaService notaService;

    @GetMapping
    @Operation(summary = "Listar turmas vinculadas ao professor autenticado (filtro opcional por cursoId)")
    public ResponseEntity<List<TurmaResponse>> listarMinhasTurmas(@RequestParam(required = false) Long cursoId) {
        Long professorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(frequenciaService.listarTurmasDoProfessor(professorId, cursoId));
    }

    @GetMapping("/{turmaId}/frequencias")
    @Operation(summary = "Consultar registros de frequencia de uma turma do professor (HUpr-01)")
    public ResponseEntity<List<FrequenciaResponse>> listarFrequencias(
            @PathVariable Long turmaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data
    ) {
        Long professorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(frequenciaService.listarFrequencias(professorId, turmaId, data));
    }

    @PutMapping("/{turmaId}/frequencias")
    @Operation(summary = "Registrar ou retificar frequencias em lote para uma data de aula (HUpr-01)")
    public ResponseEntity<List<FrequenciaResponse>> registrarFrequencias(
            @PathVariable Long turmaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @Valid @RequestBody RegistrarFrequenciaLoteRequest request
    ) {
        Long professorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(frequenciaService.registrarFrequenciaEmLote(professorId, turmaId, data, request));
    }

    @GetMapping("/{turmaId}/notas")
    @Operation(summary = "Listar notas lancadas em uma turma do professor (HUpr-02)")
    public ResponseEntity<List<NotaResponse>> listarNotas(
            @PathVariable Long turmaId,
            @RequestParam(required = false) Long alunoId
    ) {
        Long professorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(notaService.listarNotasDaTurma(professorId, turmaId, alunoId));
    }

    @PostMapping("/{turmaId}/notas")
    @Operation(summary = "Lancar nota de aluno conforme tipo de avaliacao configurado na turma (HUpr-02)")
    public ResponseEntity<NotaResponse> lancarNota(
            @PathVariable Long turmaId,
            @Valid @RequestBody LancarNotaRequest request
    ) {
        Long professorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notaService.lancarNota(professorId, turmaId, request));
    }

    @PutMapping("/{turmaId}/notas/{notaId}")
    @Operation(summary = "Atualizar nota ja lancada na turma (HUpr-02)")
    public ResponseEntity<NotaResponse> atualizarNota(
            @PathVariable Long turmaId,
            @PathVariable Long notaId,
            @Valid @RequestBody AtualizarNotaRequest request
    ) {
        Long professorId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(notaService.atualizarNota(professorId, turmaId, notaId, request));
    }

    @DeleteMapping("/{turmaId}/notas/{notaId}")
    @Operation(summary = "Excluir nota lancada na turma (HUpr-02)")
    public ResponseEntity<Void> excluirNota(
            @PathVariable Long turmaId,
            @PathVariable Long notaId
    ) {
        Long professorId = SecurityUtils.getCurrentUser().getId();
        notaService.excluirNota(professorId, turmaId, notaId);
        return ResponseEntity.noContent().build();
    }
}
