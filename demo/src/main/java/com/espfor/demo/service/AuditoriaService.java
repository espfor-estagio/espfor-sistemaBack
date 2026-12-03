package com.espfor.demo.service;

import com.espfor.demo.dto.auditoria.AuditLogResponse;
import com.espfor.demo.dto.auditoria.PaginaAuditLogResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.model.AuditLog;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.repository.AuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public PaginaAuditLogResponse consultarLogs(
            String acaoFiltro,
            Long autorId,
            String entidade,
            LocalDate inicio,
            LocalDate fim,
            int page,
            int size
    ) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new BusinessException("A data final da auditoria nao pode ser anterior a data inicial.");
        }
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);

        List<AcaoAuditoria> acoes = resolverAcoesFiltro(acaoFiltro);
        LocalDateTime inicioDt = inicio != null ? inicio.atStartOfDay() : null;
        LocalDateTime fimDt = fim != null ? fim.atTime(LocalTime.MAX).withNano(0) : null;
        String entidadeLimpa = (entidade != null && !entidade.isBlank()) ? entidade.trim() : null;

        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (acoes != null && !acoes.isEmpty()) {
                predicates.add(root.get("acao").in(acoes));
            }
            if (autorId != null) {
                predicates.add(cb.equal(root.get("autor").get("id"), autorId));
            }
            if (entidadeLimpa != null) {
                predicates.add(cb.equal(cb.lower(root.get("entidade")), entidadeLimpa.toLowerCase(Locale.ROOT)));
            }
            if (inicioDt != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("criadoEm"), inicioDt));
            }
            if (fimDt != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("criadoEm"), fimDt));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Order.desc("criadoEm"), Sort.Order.desc("id")));
        Page<AuditLogResponse> pagina = auditLogRepository.findAll(spec, pageable).map(AuditLogResponse::fromEntity);
        return PaginaAuditLogResponse.fromPage(pagina);
    }

    public List<AcaoAuditoria> listarAcoesDisponiveis() {
        return List.of(AcaoAuditoria.values());
    }

    private List<AcaoAuditoria> resolverAcoesFiltro(String acaoFiltro) {
        if (acaoFiltro == null || acaoFiltro.isBlank()) {
            return null;
        }
        String normalizada = acaoFiltro.trim().toUpperCase(Locale.ROOT);
        if ("ALTERACAO_PERFIL_STATUS".equals(normalizada)) {
            return List.of(AcaoAuditoria.ALTERACAO_PERFIL_USUARIO, AcaoAuditoria.ALTERACAO_STATUS_USUARIO);
        }
        if ("EMISSAO_CERTIFICADO".equals(normalizada)) {
            return List.of(
                    AcaoAuditoria.EMISSAO_CERTIFICADO,
                    AcaoAuditoria.EMISSAO_CERTIFICADO_CURSO,
                    AcaoAuditoria.EMISSAO_CERTIFICADO_PALESTRA
            );
        }
        try {
            return List.of(AcaoAuditoria.valueOf(normalizada));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Acao de auditoria invalida: '" + acaoFiltro + "'.");
        }
    }
}
