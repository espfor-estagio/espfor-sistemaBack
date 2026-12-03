-- Etapa 3: Execucao Academica em Sala de Aula (Frequencias, Notas e Materiais Didaticos)

CREATE TABLE frequencias (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    turma_id INTEGER NOT NULL,
    aluno_id INTEGER NOT NULL,
    data_aula VARCHAR(20) NOT NULL,
    presente BOOLEAN NOT NULL,
    observacao TEXT,
    registrado_por_id INTEGER NOT NULL,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL,
    CONSTRAINT uq_frequencias_turma_aluno_data UNIQUE (turma_id, aluno_id, data_aula),
    CONSTRAINT fk_frequencias_turma
        FOREIGN KEY (turma_id) REFERENCES turmas (id),
    CONSTRAINT fk_frequencias_aluno
        FOREIGN KEY (aluno_id) REFERENCES usuarios (id),
    CONSTRAINT fk_frequencias_registrado_por
        FOREIGN KEY (registrado_por_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_frequencias_turma_data ON frequencias (turma_id, data_aula);
CREATE INDEX idx_frequencias_turma_aluno ON frequencias (turma_id, aluno_id);

CREATE TABLE notas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    turma_id INTEGER NOT NULL,
    aluno_id INTEGER NOT NULL,
    tipo_avaliacao_id INTEGER NOT NULL,
    descricao_avaliacao VARCHAR(150) NOT NULL,
    valor_numerico DOUBLE,
    conceito VARCHAR(50),
    observacao TEXT,
    lancado_por_id INTEGER NOT NULL,
    lancado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL,
    CONSTRAINT fk_notas_turma
        FOREIGN KEY (turma_id) REFERENCES turmas (id),
    CONSTRAINT fk_notas_aluno
        FOREIGN KEY (aluno_id) REFERENCES usuarios (id),
    CONSTRAINT fk_notas_tipo_avaliacao
        FOREIGN KEY (tipo_avaliacao_id) REFERENCES tipos_avaliacao (id),
    CONSTRAINT fk_notas_lancado_por
        FOREIGN KEY (lancado_por_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_notas_turma_aluno ON notas (turma_id, aluno_id);

CREATE TABLE materiais_curso (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    curso_id INTEGER NOT NULL,
    turma_id INTEGER NOT NULL,
    titulo VARCHAR(200) NOT NULL,
    descricao TEXT,
    arquivo_path VARCHAR(500) NOT NULL,
    nome_original VARCHAR(255) NOT NULL,
    content_type VARCHAR(120),
    tamanho_bytes INTEGER NOT NULL,
    enviado_por_id INTEGER NOT NULL,
    criado_em VARCHAR(40) NOT NULL,
    CONSTRAINT fk_materiais_curso_curso
        FOREIGN KEY (curso_id) REFERENCES cursos (id),
    CONSTRAINT fk_materiais_curso_turma
        FOREIGN KEY (turma_id) REFERENCES turmas (id),
    CONSTRAINT fk_materiais_curso_enviado_por
        FOREIGN KEY (enviado_por_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_materiais_curso_turma ON materiais_curso (turma_id, criado_em);
