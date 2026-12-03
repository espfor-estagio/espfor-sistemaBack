CREATE TABLE modelos_documento (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome TEXT NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('DECLARACAO_CURSO','CERTIFICADO_CURSO','CERTIFICADO_PALESTRA_ALUNO','CERTIFICADO_PALESTRA_PALESTRANTE')),
    conteudo_html TEXT NOT NULL,
    ativo INTEGER NOT NULL DEFAULT 1,
    criado_por_id INTEGER NOT NULL REFERENCES usuarios(id),
    atualizado_em TEXT NOT NULL
);

CREATE TABLE solicitacoes_documento (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    aluno_id INTEGER NOT NULL REFERENCES usuarios(id),
    curso_id INTEGER NOT NULL REFERENCES cursos(id),
    turma_id INTEGER REFERENCES turmas(id),
    tipo TEXT NOT NULL CHECK (tipo IN ('DECLARACAO','CERTIFICADO')),
    status TEXT NOT NULL DEFAULT 'PENDENTE' CHECK (status IN ('PENDENTE','APROVADA','RECUSADA')),
    justificativa_recusa TEXT,
    modelo_id INTEGER REFERENCES modelos_documento(id),
    arquivo_pdf_path TEXT,
    codigo_autenticidade TEXT UNIQUE,
    analisado_por_id INTEGER REFERENCES usuarios(id),
    solicitado_em TEXT NOT NULL,
    analisado_em TEXT
);

CREATE TABLE certificados_palestra (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    palestra_id INTEGER NOT NULL REFERENCES palestras(id),
    usuario_id INTEGER NOT NULL REFERENCES usuarios(id),
    papel TEXT NOT NULL CHECK (papel IN ('ALUNO','PALESTRANTE')),
    modelo_id INTEGER NOT NULL REFERENCES modelos_documento(id),
    arquivo_pdf_path TEXT NOT NULL,
    codigo_autenticidade TEXT NOT NULL UNIQUE,
    emitido_por_id INTEGER NOT NULL REFERENCES usuarios(id),
    emitido_em TEXT NOT NULL,
    UNIQUE(palestra_id, usuario_id, papel)
);

CREATE TABLE notificacoes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    destinatario_id INTEGER NOT NULL REFERENCES usuarios(id),
    titulo TEXT NOT NULL,
    mensagem TEXT NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('PALESTRA','LEMBRETE','DOCUMENTO_APROVADO','DOCUMENTO_RECUSADO','GERAL')),
    lida INTEGER NOT NULL DEFAULT 0,
    anexo_tipo TEXT,
    anexo_referencia_id INTEGER,
    criado_por_id INTEGER REFERENCES usuarios(id),
    criado_em TEXT NOT NULL
);

CREATE TABLE palestras_lembretes_enviados (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    palestra_id INTEGER NOT NULL REFERENCES palestras(id),
    tipo_lembrete TEXT NOT NULL,
    enviado_em TEXT NOT NULL,
    UNIQUE(palestra_id, tipo_lembrete)
);

CREATE INDEX idx_notif_dest_lida ON notificacoes(destinatario_id, lida);
CREATE INDEX idx_solic_doc_status ON solicitacoes_documento(status, aluno_id);