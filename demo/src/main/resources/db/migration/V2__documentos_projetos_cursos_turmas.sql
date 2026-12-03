-- Etapa 2: Validacao Documental, Projetos, Cursos, Inscricoes e Enturmacao

CREATE TABLE documentos_identificacao (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    aluno_id INTEGER NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    arquivo_path VARCHAR(500) NOT NULL,
    nome_original VARCHAR(255) NOT NULL,
    content_type VARCHAR(100),
    status VARCHAR(20) NOT NULL,
    justificativa_recusa VARCHAR(500),
    analisado_por_id INTEGER,
    analisado_em VARCHAR(40),
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL,
    CONSTRAINT fk_doc_ident_aluno
        FOREIGN KEY (aluno_id) REFERENCES usuarios (id),
    CONSTRAINT fk_doc_ident_analisado_por
        FOREIGN KEY (analisado_por_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_doc_ident_aluno_status ON documentos_identificacao (aluno_id, status);
CREATE INDEX idx_doc_ident_status_criado ON documentos_identificacao (status, criado_em);

CREATE TABLE projetos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome VARCHAR(200) NOT NULL,
    responsavel VARCHAR(150) NOT NULL,
    descricao TEXT,
    data_inicio VARCHAR(20) NOT NULL,
    data_fim VARCHAR(20) NOT NULL,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL
);

CREATE TABLE cursos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    projeto_id INTEGER,
    nome VARCHAR(200) NOT NULL,
    carga_horaria INTEGER NOT NULL,
    quantidade_vagas INTEGER NOT NULL,
    descricao_catalogo TEXT,
    data_inicio VARCHAR(20) NOT NULL,
    data_fim VARCHAR(20) NOT NULL,
    dias_horarios VARCHAR(255),
    inscricao_inicio VARCHAR(20),
    inscricao_fim VARCHAR(20),
    ativo BOOLEAN NOT NULL DEFAULT 1,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL,
    CONSTRAINT fk_cursos_projeto
        FOREIGN KEY (projeto_id) REFERENCES projetos (id) ON DELETE SET NULL
);

CREATE INDEX idx_cursos_projeto ON cursos (projeto_id);
CREATE INDEX idx_cursos_ativo ON cursos (ativo);

CREATE TABLE inscricoes_cursos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    curso_id INTEGER NOT NULL,
    aluno_id INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL,
    justificativa_recusa VARCHAR(500),
    analisado_por_id INTEGER,
    analisado_em VARCHAR(40),
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL,
    CONSTRAINT uq_inscricoes_curso_aluno UNIQUE (curso_id, aluno_id),
    CONSTRAINT fk_inscricoes_curso
        FOREIGN KEY (curso_id) REFERENCES cursos (id),
    CONSTRAINT fk_inscricoes_aluno
        FOREIGN KEY (aluno_id) REFERENCES usuarios (id),
    CONSTRAINT fk_inscricoes_analisado_por
        FOREIGN KEY (analisado_por_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_inscricoes_curso_status ON inscricoes_cursos (curso_id, status);
CREATE INDEX idx_inscricoes_aluno ON inscricoes_cursos (aluno_id);

CREATE TABLE turmas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    curso_id INTEGER NOT NULL,
    professor_id INTEGER,
    tipo_avaliacao_id INTEGER,
    nome VARCHAR(150) NOT NULL,
    dias_semana VARCHAR(150) NOT NULL,
    horarios VARCHAR(150) NOT NULL,
    sala_ambiente VARCHAR(150),
    data_inicio VARCHAR(20) NOT NULL,
    data_fim VARCHAR(20) NOT NULL,
    limite_vagas INTEGER NOT NULL,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL,
    CONSTRAINT fk_turmas_curso
        FOREIGN KEY (curso_id) REFERENCES cursos (id),
    CONSTRAINT fk_turmas_professor
        FOREIGN KEY (professor_id) REFERENCES usuarios (id),
    CONSTRAINT fk_turmas_tipo_avaliacao
        FOREIGN KEY (tipo_avaliacao_id) REFERENCES tipos_avaliacao (id)
);

CREATE INDEX idx_turmas_curso ON turmas (curso_id);

CREATE TABLE matriculas_turmas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    turma_id INTEGER NOT NULL,
    aluno_id INTEGER NOT NULL,
    inscricao_id INTEGER NOT NULL,
    matriculado_em VARCHAR(40) NOT NULL,
    CONSTRAINT uq_matriculas_turma_aluno UNIQUE (turma_id, aluno_id),
    CONSTRAINT fk_matriculas_turma
        FOREIGN KEY (turma_id) REFERENCES turmas (id),
    CONSTRAINT fk_matriculas_aluno
        FOREIGN KEY (aluno_id) REFERENCES usuarios (id),
    CONSTRAINT fk_matriculas_inscricao
        FOREIGN KEY (inscricao_id) REFERENCES inscricoes_cursos (id)
);

CREATE INDEX idx_matriculas_turma ON matriculas_turmas (turma_id);
CREATE INDEX idx_matriculas_aluno ON matriculas_turmas (aluno_id);
