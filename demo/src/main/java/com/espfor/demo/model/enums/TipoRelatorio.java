package com.espfor.demo.model.enums;

import com.espfor.demo.exception.BusinessException;
import java.util.Locale;
import java.util.Set;

public enum TipoRelatorio {
    INSCRICOES_CURSOS(
            "Inscricoes e Matriculas por Curso",
            "Relatorio detalhado de solicitacoes de inscricao, aprovacao e enturmacao em cursos.",
            Set.of(PerfilUsuario.ADMIN, PerfilUsuario.COORDENADOR, PerfilUsuario.SECRETARIA)
    ),
    OCUPACAO_DESEMPENHO_TURMAS(
            "Ocupacao e Desempenho de Turmas",
            "Relatorio de vagas preenchidas, frequencia media e notas por turma.",
            Set.of(PerfilUsuario.ADMIN, PerfilUsuario.COORDENADOR, PerfilUsuario.SECRETARIA)
    ),
    DOCUMENTOS_CERTIFICADOS(
            "Documentos e Certificados Emitidos",
            "Relatorio de declaracoes e certificados de cursos e palestras emitidos no periodo.",
            Set.of(PerfilUsuario.ADMIN, PerfilUsuario.COORDENADOR, PerfilUsuario.SECRETARIA)
    ),
    PARTICIPACAO_PALESTRAS(
            "Participacao em Palestras",
            "Relatorio de eventos cientificos, inscritos, taxa de presenca e certificados emitidos.",
            Set.of(PerfilUsuario.ADMIN, PerfilUsuario.COORDENADOR, PerfilUsuario.SECRETARIA)
    ),
    CONSOLIDADO_GERENCIAL(
            "Consolidado Gerencial",
            "Visao executiva consolidada de cursos, palestras, usuarios e certificacoes da instituicao.",
            Set.of(PerfilUsuario.ADMIN)
    );

    private final String titulo;
    private final String descricao;
    private final Set<PerfilUsuario> perfisPermitidos;

    TipoRelatorio(String titulo, String descricao, Set<PerfilUsuario> perfisPermitidos) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.perfisPermitidos = perfisPermitidos;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean isPermitidoPara(PerfilUsuario perfil) {
        return perfil != null && perfisPermitidos.contains(perfil);
    }

    public static TipoRelatorio fromParam(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new BusinessException("Tipo de relatorio obrigatorio.");
        }
        String normalizado = valor.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        try {
            return TipoRelatorio.valueOf(normalizado);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(
                    "Tipo de relatorio invalido: '" + valor + "'. Valores aceitos: "
                            + "INSCRICOES_CURSOS, OCUPACAO_DESEMPENHO_TURMAS, DOCUMENTOS_CERTIFICADOS, "
                            + "PARTICIPACAO_PALESTRAS, CONSOLIDADO_GERENCIAL."
            );
        }
    }
}
