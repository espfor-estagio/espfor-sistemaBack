package com.espfor.demo.service;

import com.espfor.demo.exception.BusinessException;

public final class CpfUtils {

    private CpfUtils() {
    }

    public static String normalize(String cpf) {
        if (cpf == null) {
            throw new BusinessException("CPF obrigatorio.");
        }
        String digits = cpf.replaceAll("\\D", "");
        if (digits.length() != 11) {
            throw new BusinessException("CPF deve conter exatamente 11 digitos numericos.");
        }
        return digits;
    }
}
