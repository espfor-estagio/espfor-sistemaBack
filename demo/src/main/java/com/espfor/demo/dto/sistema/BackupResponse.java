package com.espfor.demo.dto.sistema;

import java.time.LocalDateTime;

public record BackupResponse(
        String arquivo,
        long tamanhoBytes,
        LocalDateTime criadoEm,
        String downloadUrl
) {
}
