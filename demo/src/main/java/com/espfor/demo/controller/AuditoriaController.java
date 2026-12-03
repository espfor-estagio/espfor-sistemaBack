package com.espfor.demo.controller;

import com.espfor.demo.dto.auditoria.PaginaAuditLogResponse;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.service.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auditoria")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Auditoria de Acoes Criticas", description = "Consulta paginada e filtrada da trilha de auditoria do sistema (HUadm-06)")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @GetMapping
    @Operation(summary = "Consultar logs de auditoria paginados com filtros por acao, autor, entidade e periodo (HUadm-06)")
    public ResponseEntity<PaginaAuditLogResponse> listar(
            @RequestParam(required = false) String acao,
            @RequestParam(required = false) Long autorId,
            @RequestParam(required = false) String entidade,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        LocalDate inicioResolvido = inicio != null ? inicio : dataInicio;
        LocalDate fimResolvido = fim != null ? fim : dataFim;
        return ResponseEntity.ok(
                auditoriaService.consultarLogs(acao, autorId, entidade, inicioResolvido, fimResolvido, page, size)
        );
    }

    @GetMapping("/acoes")
    @Operation(summary = "Listar todas as acoes auditaveis disponiveis para filtro (HUadm-06)")
    public ResponseEntity<List<AcaoAuditoria>> listarAcoes() {
        return ResponseEntity.ok(auditoriaService.listarAcoesDisponiveis());
    }
}
