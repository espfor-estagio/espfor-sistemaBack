package com.espfor.demo.controller;

import com.espfor.demo.dto.sistema.BackupResponse;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.DatabaseBackupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/sistema")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Operacao e Backup SQLite", description = "Rotina de backup online seguro do SQLite via VACUUM INTO sem corrupcao de WAL")
public class AdminSistemaController {

    private final DatabaseBackupService databaseBackupService;

    @PostMapping("/backup")
    @Operation(summary = "Gerar backup online consistente do banco SQLite via VACUUM INTO")
    public ResponseEntity<BackupResponse> gerarBackup() {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(databaseBackupService.executarBackupOnline(adminId));
    }

    @GetMapping("/backups")
    @Operation(summary = "Listar arquivos de backup SQLite gerados")
    public ResponseEntity<List<BackupResponse>> listarBackups() {
        return ResponseEntity.ok(databaseBackupService.listarBackups());
    }

    @GetMapping("/backups/{arquivo}/download")
    @Operation(summary = "Baixar um arquivo de backup SQLite gerado")
    public ResponseEntity<Resource> baixarBackup(@PathVariable String arquivo) {
        Resource resource = databaseBackupService.carregarBackup(arquivo);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(arquivo).build().toString())
                .body(resource);
    }
}
