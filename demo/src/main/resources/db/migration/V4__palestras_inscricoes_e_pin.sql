-- Etapa 4: Eventos Cientificos, Palestras, Materiais e Controle de Presenca via PIN

CREATE TABLE palestras (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    titulo VARCHAR(200) NOT NULL,
    descricao TEXT,
    data_evento VARCHAR(20) NOT NULL,
    horario_inicio VARCHAR(10) NOT NULL,
    horario_fim VARCHAR(10) NOT NULL,
    local_ou_link VARCHAR(255) NOT NULL,
    limite_vagas INTEGER NOT NULL,
    banner_path VARCHAR(500),
    palestrante_id INTEGER NOT NULL,
    status VARCHAR(30) NOT NULL,
    codigo_pin VARCHAR(12),
    pin_liberado BOOLEAN NOT NULL DEFAULT 0,
    pin_atualizado_em VARCHAR(40),
    criado_por_id INTEGER NOT NULL,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL,
    CONSTRAINT fk_palestras_palestrante
        FOREIGN KEY (palestrante_id) REFERENCES usuarios (id),
    CONSTRAINT fk_palestras_criado_por
        FOREIGN KEY (criado_por_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_palestras_status_data ON palestras (status, data_evento);
CREATE INDEX idx_palestras_palestrante ON palestras (palestrante_id, data_evento);

CREATE TABLE inscricoes_palestras (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    palestra_id INTEGER NOT NULL,
    aluno_id INTEGER NOT NULL,
    cpf_aluno VARCHAR(11) NOT NULL,
    unidade_saude_id INTEGER NOT NULL,
    status_presenca VARCHAR(20) NOT NULL,
    confirmado_via_pin BOOLEAN NOT NULL DEFAULT 0,
    confirmado_em VARCHAR(40),
    validado_manualmente_por_id INTEGER,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL,
    CONSTRAINT uq_inscricoes_palestra_aluno UNIQUE (palestra_id, aluno_id),
    CONSTRAINT uq_inscricoes_palestra_cpf UNIQUE (palestra_id, cpf_aluno),
    CONSTRAINT fk_inscricoes_palestra
        FOREIGN KEY (palestra_id) REFERENCES palestras (id),
    CONSTRAINT fk_inscricoes_palestra_aluno
        FOREIGN KEY (aluno_id) REFERENCES usuarios (id),
    CONSTRAINT fk_inscricoes_palestra_unidade
        FOREIGN KEY (unidade_saude_id) REFERENCES unidades_saude (id),
    CONSTRAINT fk_inscricoes_palestra_validador
        FOREIGN KEY (validado_manualmente_por_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_inscricoes_palestra_status ON inscricoes_palestras (palestra_id, status_presenca);
CREATE INDEX idx_inscricoes_palestra_aluno ON inscricoes_palestras (aluno_id);

CREATE TABLE materiais_palestra (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    palestra_id INTEGER NOT NULL,
    titulo VARCHAR(200) NOT NULL,
    descricao TEXT,
    arquivo_path VARCHAR(500) NOT NULL,
    nome_original VARCHAR(255) NOT NULL,
    content_type VARCHAR(120),
    tamanho_bytes INTEGER NOT NULL,
    enviado_por_id INTEGER NOT NULL,
    criado_em VARCHAR(40) NOT NULL,
    CONSTRAINT fk_materiais_palestra_palestra
        FOREIGN KEY (palestra_id) REFERENCES palestras (id),
    CONSTRAINT fk_materiais_palestra_enviado_por
        FOREIGN KEY (enviado_por_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_materiais_palestra_palestra ON materiais_palestra (palestra_id, criado_em);
