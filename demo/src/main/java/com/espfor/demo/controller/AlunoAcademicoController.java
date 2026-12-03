package com.espfor.demo.controller;

import com.espfor.demo.dto.academico.DesempenhoTurmaResponse;
import com.espfor.demo.dto.academico.MaterialCursoResponse;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.DesempenhoAcademicoService;
import com.espfor.demo.service.MaterialCursoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alunos/me")
@PreAuthorize("hasRole('ALUNO')")
@RequiredArgsConstructor
@Tag(name = "Aluno — Desempenho e Materiais", description = "Consulta de frequencias, notas e download de materiais didaticos das turmas matriculadas (HUal-05, HUal-07)")
public class AlunoAcademicoController {

    private final DesempenhoAcademicoService desempenhoAcademicoService;
    private final MaterialCursoService materialCursoService;

    @GetMapping("/desempenho")
    @Operation(summary = "Consultar frequencias e notas discriminadas por curso/turma matriculada (HUal-05)")
    public ResponseEntity<List<DesempenhoTurmaResponse>> consultarDesempenho(
            @RequestParam(required = false) Long cursoId,
            @RequestParam(required = false) Long turmaId
    ) {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(desempenhoAcademicoService.consultarDesempenhoDoAluno(alunoId, cursoId, turmaId));
    }

    @GetMapping("/materiais")
    @Operation(summary = "Listar todos os materiais didaticos das turmas em que o aluno esta matriculado (HUal-07)")
    public ResponseEntity<List<MaterialCursoResponse>> listarTodosMateriais() {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(materialCursoService.listarTodosMateriaisDoAluno(alunoId));
    }

    @GetMapping("/turmas/{turmaId}/materiais")
    @Operation(summary = "Listar materiais didaticos de uma turma especifica em que o aluno esta matriculado (HUal-07)")
    public ResponseEntity<List<MaterialCursoResponse>> listarMateriaisDaTurma(@PathVariable Long turmaId) {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(materialCursoService.listarPorTurmaParaAluno(alunoId, turmaId));
    }

    @GetMapping("/turmas/{turmaId}/materiais/{materialId}/download")
    @Operation(summary = "Baixar material didatico de uma turma em que o aluno esta matriculado (HUal-07)")
    public ResponseEntity<Resource> baixarMaterialDaTurma(
            @PathVariable Long turmaId,
            @PathVariable Long materialId
    ) {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        MaterialCursoService.ArquivoMaterial arquivo =
                materialCursoService.carregarArquivoParaAluno(alunoId, turmaId, materialId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(arquivo.nomeOriginal()).build().toString())
                .body(arquivo.resource());
    }
}
