package com.espfor.demo.service;

import com.espfor.demo.model.AuditLog;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public AuditLog registrar(Usuario autor, AcaoAuditoria acao, String entidade, Long entidadeId, String detalhes) {
        AuditLog log = AuditLog.builder()
                .autor(autor)
                .autorEmail(autor != null ? autor.getEmail() : "sistema")
                .autorPerfil(autor != null ? autor.getPerfil() : null)
                .acao(acao)
                .entidade(entidade)
                .entidadeId(entidadeId)
                .detalhes(detalhes)
                .build();
        return auditLogRepository.save(log);
    }
}
