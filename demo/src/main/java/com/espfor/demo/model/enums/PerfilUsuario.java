package com.espfor.demo.model.enums;

public enum PerfilUsuario {
    ADMIN,
    COORDENADOR,
    SECRETARIA,
    PROFESSOR,
    PALESTRANTE,
    ALUNO;

    public boolean isAutoCadastroPermitido() {
        return this == ALUNO || this == PROFESSOR || this == PALESTRANTE;
    }

    public boolean isContaGestao() {
        return this == ADMIN || this == COORDENADOR || this == SECRETARIA;
    }
}
