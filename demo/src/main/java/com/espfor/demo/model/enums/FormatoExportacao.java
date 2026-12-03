package com.espfor.demo.model.enums;

import com.espfor.demo.exception.BusinessException;
import java.util.Locale;

public enum FormatoExportacao {
    PDF,
    CSV;

    public static FormatoExportacao fromParam(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new BusinessException("Formato de exportacao obrigatorio (PDF ou CSV).");
        }
        try {
            return FormatoExportacao.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Formato de exportacao invalido: '" + valor + "'. Utilize PDF ou CSV.");
        }
    }
}
