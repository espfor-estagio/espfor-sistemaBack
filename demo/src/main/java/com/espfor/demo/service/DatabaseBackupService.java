package com.espfor.demo.service;

import com.espfor.demo.dto.sistema.BackupResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.repository.UsuarioRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DatabaseBackupService {

    private static final String BACKUP_SUBDIR = "backups";
    private static final DateTimeFormatter FILE_TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private final JdbcTemplate jdbcTemplate;
    private final FileStorageService fileStorageService;
    private final UsuarioRepository usuarioRepository;
    private final AuditService auditService;

    public BackupResponse executarBackupOnline(Long adminId) {
        Usuario admin = usuarioRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Administrador nao encontrado."));

        Path backupDir = fileStorageService.getRootLocation().resolve(BACKUP_SUBDIR).normalize();
        try {
            Files.createDirectories(backupDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Nao foi possivel criar diretorio de backups.", ex);
        }

        String nomeArquivo = "espfor-backup-" + LocalDateTime.now().format(FILE_TS_FORMAT) + ".db";
        Path destino = backupDir.resolve(nomeArquivo).normalize();
        if (!destino.startsWith(backupDir)) {
            throw new BusinessException("Nome de arquivo de backup invalido.");
        }

        // VACUUM INTO gera copia consistente online mesmo em modo WAL
        String caminhoSeguro = destino.toAbsolutePath().toString().replace("'", "''");
        jdbcTemplate.execute("VACUUM INTO '" + caminhoSeguro + "'");

        long tamanho;
        try {
            tamanho = Files.size(destino);
        } catch (IOException ex) {
            throw new IllegalStateException("Falha ao verificar tamanho do backup gerado.", ex);
        }

        auditService.registrar(
                admin,
                AcaoAuditoria.BACKUP_BANCO_DADOS,
                "Database",
                null,
                "Backup online SQLite gerado via VACUUM INTO: " + nomeArquivo + " (" + tamanho + " bytes)"
        );

        return new BackupResponse(
                nomeArquivo,
                tamanho,
                LocalDateTime.now().withNano(0),
                "/api/admin/sistema/backups/" + nomeArquivo + "/download"
        );
    }

    public List<BackupResponse> listarBackups() {
        Path backupDir = fileStorageService.getRootLocation().resolve(BACKUP_SUBDIR).normalize();
        if (!Files.exists(backupDir)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.list(backupDir)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".db"))
                    .sorted(Comparator.comparing(this::ultimaModificacao).reversed())
                    .map(this::toBackupResponse)
                    .toList();
        } catch (IOException ex) {
            throw new IllegalStateException("Erro ao listar backups disponiveis.", ex);
        }
    }

    public Resource carregarBackup(String nomeArquivo) {
        if (nomeArquivo == null || nomeArquivo.isBlank()
                || nomeArquivo.contains("/") || nomeArquivo.contains("\\") || nomeArquivo.contains("..")
                || !nomeArquivo.endsWith(".db")) {
            throw new BusinessException("Nome de arquivo de backup invalido.");
        }
        return fileStorageService.loadAsResource(BACKUP_SUBDIR + "/" + nomeArquivo);
    }

    private BackupResponse toBackupResponse(Path path) {
        String nome = path.getFileName().toString();
        long tamanho = 0L;
        try {
            tamanho = Files.size(path);
        } catch (IOException ignored) {
        }
        LocalDateTime criadoEm = LocalDateTime.ofInstant(ultimaModificacao(path), ZoneId.systemDefault()).withNano(0);
        return new BackupResponse(nome, tamanho, criadoEm, "/api/admin/sistema/backups/" + nome + "/download");
    }

    private Instant ultimaModificacao(Path path) {
        try {
            return Files.getLastModifiedTime(path).toInstant();
        } catch (IOException ex) {
            return Instant.EPOCH;
        }
    }
}
