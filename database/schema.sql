-- ============================================================================
-- Schema Relacional Normalizado (SQLite 3)
-- Projeto: Sistema de Gestão de Prova Social e Reputação Local (TCC)
-- ============================================================================

PRAGMA foreign_keys = ON;

-- ----------------------------------------------------------------------------
-- 1. Tabela de Empresas (Tenants do SaaS B2B)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS empresas (
    id_empresa INTEGER PRIMARY KEY AUTOINCREMENT,
    nome_fantasia VARCHAR(150) NOT NULL,
    cnpj VARCHAR(18) NOT NULL UNIQUE,
    link_google_review VARCHAR(500) NOT NULL,
    cep VARCHAR(9),
    logradouro VARCHAR(200),
    cidade VARCHAR(100),
    uf VARCHAR(2),
    criado_em DATETIME NOT NULL DEFAULT (datetime('now', 'localtime'))
);

-- ----------------------------------------------------------------------------
-- 2. Tabela de Usuários (Gestores e Atendentes vinculados à empresa)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario INTEGER PRIMARY KEY AUTOINCREMENT,
    id_empresa INTEGER NOT NULL,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(20) NOT NULL DEFAULT 'ADMIN' CHECK (perfil IN ('ADMIN', 'ATENDENTE')),
    ativo BOOLEAN NOT NULL DEFAULT 1,
    criado_em DATETIME NOT NULL DEFAULT (datetime('now', 'localtime')),
    CONSTRAINT fk_usuarios_empresa
        FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_usuarios_empresa
    ON usuarios (id_empresa);

-- ----------------------------------------------------------------------------
-- 3. Tabela de Profissionais (Atendentes, médicos, consultores avaliados)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS profissionais (
    id_profissional INTEGER PRIMARY KEY AUTOINCREMENT,
    id_empresa INTEGER NOT NULL,
    nome VARCHAR(120) NOT NULL,
    cargo_especialidade VARCHAR(100),
    ativo BOOLEAN NOT NULL DEFAULT 1,
    criado_em DATETIME NOT NULL DEFAULT (datetime('now', 'localtime')),
    CONSTRAINT fk_profissionais_empresa
        FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_profissionais_empresa_ativo
    ON profissionais (id_empresa, ativo);

-- ----------------------------------------------------------------------------
-- 4. Tabela de Campanhas de Coleta (Canais: WhatsApp, Totem, QR Code, Web)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS campanhas_coleta (
    id_campanha INTEGER PRIMARY KEY AUTOINCREMENT,
    id_empresa INTEGER NOT NULL,
    titulo VARCHAR(120) NOT NULL,
    canal VARCHAR(20) NOT NULL DEFAULT 'LINK_WEB' CHECK (canal IN ('WHATSAPP', 'TOTEM', 'QRCODE', 'LINK_WEB')),
    codigo_slug VARCHAR(60) NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT 1,
    criado_em DATETIME NOT NULL DEFAULT (datetime('now', 'localtime')),
    CONSTRAINT fk_campanhas_empresa
        FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa)
        ON DELETE CASCADE,
    CONSTRAINT uq_campanha_empresa_slug
        UNIQUE (id_empresa, codigo_slug)
);

CREATE INDEX IF NOT EXISTS idx_campanhas_empresa_ativa
    ON campanhas_coleta (id_empresa, ativa);

-- ----------------------------------------------------------------------------
-- 5. Tabela de Avaliações (Núcleo de Triagem Inteligente e Cálculo de NPS)
-- Regra de negócio:
--   - Notas 4 e 5 (Promotores): redirecionado_google = 1, status_tratativa = 'NAO_APLICAVEL'
--   - Notas 1, 2 e 3 (Detratores): redirecionado_google = 0, status_tratativa = 'PENDENTE'
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS avaliacoes (
    id_avaliacao INTEGER PRIMARY KEY AUTOINCREMENT,
    id_empresa INTEGER NOT NULL,
    id_profissional INTEGER,
    id_campanha INTEGER,
    nome_cliente VARCHAR(100),
    telefone_cliente VARCHAR(20),
    nota INTEGER NOT NULL CHECK (nota BETWEEN 1 AND 5),
    comentario_interno TEXT,
    redirecionado_google BOOLEAN NOT NULL DEFAULT 0,
    status_tratativa VARCHAR(20) NOT NULL DEFAULT 'NAO_APLICAVEL' CHECK (status_tratativa IN ('NAO_APLICAVEL', 'PENDENTE', 'RESOLVIDO')),
    data_avaliacao DATETIME NOT NULL DEFAULT (datetime('now', 'localtime')),
    resolvido_em DATETIME,
    CONSTRAINT fk_avaliacoes_empresa
        FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa)
        ON DELETE CASCADE,
    CONSTRAINT fk_avaliacoes_profissional
        FOREIGN KEY (id_profissional) REFERENCES profissionais(id_profissional)
        ON DELETE SET NULL,
    CONSTRAINT fk_avaliacoes_campanha
        FOREIGN KEY (id_campanha) REFERENCES campanhas_coleta(id_campanha)
        ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_avaliacoes_empresa_status_data
    ON avaliacoes (id_empresa, status_tratativa, data_avaliacao);

CREATE INDEX IF NOT EXISTS idx_avaliacoes_empresa_nota
    ON avaliacoes (id_empresa, nota);
