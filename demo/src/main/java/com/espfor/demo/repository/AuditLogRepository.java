package com.espfor.demo.repository;

import com.espfor.demo.model.AuditLog;
import com.espfor.demo.model.enums.AcaoAuditoria;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findAllByOrderByCriadoEmDesc();

    List<AuditLog> findByAcaoOrderByCriadoEmDesc(AcaoAuditoria acao);

    List<AuditLog> findByEntidadeAndEntidadeIdOrderByCriadoEmDesc(String entidade, Long entidadeId);
}
