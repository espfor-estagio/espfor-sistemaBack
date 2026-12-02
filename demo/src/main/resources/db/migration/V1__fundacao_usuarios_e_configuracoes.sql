-- Etapa 1: Fundacao Arquitetural, Usuarios, Tabelas Auxiliares, Parametros Institucionais e Auditoria

CREATE TABLE unidades_saude (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome VARCHAR(150) NOT NULL UNIQUE,
    sigla VARCHAR(30),
    endereco VARCHAR(255),
    ativo BOOLEAN NOT NULL DEFAULT 1,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL
);

CREATE TABLE categorias_profissionais (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome VARCHAR(150) NOT NULL UNIQUE,
    descricao VARCHAR(255),
    ativo BOOLEAN NOT NULL DEFAULT 1,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL
);

CREATE TABLE tipos_avaliacao (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome VARCHAR(150) NOT NULL UNIQUE,
    descricao VARCHAR(255),
    escala_tipo VARCHAR(30) NOT NULL DEFAULT 'NUMERICA',
    valor_minimo DOUBLE,
    valor_maximo DOUBLE,
    ativo BOOLEAN NOT NULL DEFAULT 1,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL
);

CREATE TABLE usuarios (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome VARCHAR(150) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    cpf VARCHAR(11) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NOT NULL,
    telefone VARCHAR(30),
    perfil VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    justificativa_recusa VARCHAR(500),
    unidade_saude_id INTEGER,
    categoria_profissional_id INTEGER,
    criado_em VARCHAR(40) NOT NULL,
    atualizado_em VARCHAR(40) NOT NULL,
    CONSTRAINT fk_usuarios_unidade_saude
        FOREIGN KEY (unidade_saude_id) REFERENCES unidades_saude (id),
    CONSTRAINT fk_usuarios_categoria_profissional
        FOREIGN KEY (categoria_profissional_id) REFERENCES categorias_profissionais (id)
);

CREATE INDEX idx_usuarios_perfil_status ON usuarios (perfil, status);

CREATE TABLE parametros_institucionais (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome_instituicao VARCHAR(200) NOT NULL,
    sigla_instituicao VARCHAR(50),
    logo_path VARCHAR(500),
    nome_diretor VARCHAR(150),
    cargo_diretor VARCHAR(150),
    assinatura_path VARCHAR(500),
    template_cabecalho TEXT,
    template_rodape TEXT,
    atualizado_em VARCHAR(40) NOT NULL
);

CREATE TABLE audit_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    autor_id INTEGER,
    autor_email VARCHAR(150),
    autor_perfil VARCHAR(30),
    acao VARCHAR(80) NOT NULL,
    entidade VARCHAR(80) NOT NULL,
    entidade_id INTEGER,
    detalhes TEXT,
    criado_em VARCHAR(40) NOT NULL,
    CONSTRAINT fk_audit_logs_autor
        FOREIGN KEY (autor_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_audit_logs_acao_criado_em ON audit_logs (acao, criado_em);
CREATE INDEX idx_audit_logs_autor_id ON audit_logs (autor_id);
