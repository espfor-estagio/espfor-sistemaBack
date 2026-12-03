package com.espfor.demo.dto.auditoria;

import java.util.List;
import org.springframework.data.domain.Page;

public record PaginaAuditLogResponse(
        List<AuditLogResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public static PaginaAuditLogResponse fromPage(Page<AuditLogResponse> page) {
        return new PaginaAuditLogResponse(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
