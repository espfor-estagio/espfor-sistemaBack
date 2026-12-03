package com.espfor.demo.controller;

import com.espfor.demo.dto.dashboard.AdminDashboardResponse;
import com.espfor.demo.dto.dashboard.CoordenadorDashboardResponse;
import com.espfor.demo.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Dashboards Gerenciais", description = "Indicadores consolidados para Coordenador (HUco-01) e Administrador (HUadm-07)")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/coordenador/dashboard")
    @PreAuthorize("hasRole('COORDENADOR')")
    @Operation(summary = "Consultar cartoes de resumo do Coordenador: projetos, cursos, turmas, vagas e pendencias (HUco-01)")
    public ResponseEntity<CoordenadorDashboardResponse> dashboardCoordenador() {
        return ResponseEntity.ok(dashboardService.obterDashboardCoordenador());
    }

    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar indicadores consolidados do sistema por periodo e comparativo mensal (HUadm-07)")
    public ResponseEntity<AdminDashboardResponse> dashboardAdmin(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim
    ) {
        LocalDate inicioResolvido = inicio != null ? inicio : dataInicio;
        LocalDate fimResolvido = fim != null ? fim : dataFim;
        return ResponseEntity.ok(dashboardService.obterDashboardAdmin(inicioResolvido, fimResolvido));
    }
}
