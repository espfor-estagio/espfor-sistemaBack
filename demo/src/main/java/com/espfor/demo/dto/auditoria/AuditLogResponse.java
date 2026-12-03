package com.espfor.demo.dto.auditoria;

import com.espfor.demo.model.AuditLog;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.PerfilUsuario;
import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        Long autorId,
        String autorNome,
        String autorEmail,
        PerfilUsuario autorPerfil,
        AcaoAuditoria acao,
        String entidade,
        Long entidadeId,
        String detalhes,
        LocalDateTime criadoEm
) {
    public static AuditLogResponse fromEntity(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getAutor() != null ? log.getAutor().getId() : null,
                log.getAutor() != null ? log.getAutor().getNome() : "Sistema",
                log.getAutorEmail(),
                log.getAutorPerfil(),
                log.getAcao(),
                log.getEntidade(),
                log.getEntidadeId(),
                log.getDetalhes(),
                log.getCriadoEm()
        );
    }
}
