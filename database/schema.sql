-- ============================================================================
-- Schema Relacional Normalizado (MySQL 8.0+)
-- Projeto: Sistema de Gestão de Prova Social e Reputação Local (TCC)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS reputacao_local_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE reputacao_local_db;

-- ----------------------------------------------------------------------------
-- 1. Tabela de Empresas (Tenants do SaaS B2B)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS empresas (
    id_empresa INT AUTO_INCREMENT PRIMARY KEY,
    nome_fantasia VARCHAR(150) NOT NULL,
    cnpj VARCHAR(18) NOT NULL UNIQUE,
    link_google_review VARCHAR(500) NOT NULL,
    cep VARCHAR(9) NULL,
    logradouro VARCHAR(200) NULL,
    cidade VARCHAR(100) NULL,
    uf CHAR(2) NULL,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. Tabela de Usuários (Gestores e Atendentes vinculados à empresa)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NOT NULL,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NOT NULL,
    perfil ENUM('ADMIN', 'ATENDENTE') NOT NULL DEFAULT 'ADMIN',
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_usuarios_empresa
        FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa)
        ON DELETE CASCADE,
    INDEX idx_usuarios_empresa (id_empresa)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. Tabela de Profissionais (Atendentes, médicos, consultores avaliados)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS profissionais (
    id_profissional INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NOT NULL,
    nome VARCHAR(120) NOT NULL,
    cargo_especialidade VARCHAR(100) NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_profissionais_empresa
        FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa)
        ON DELETE CASCADE,
    INDEX idx_profissionais_empresa_ativo (id_empresa, ativo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. Tabela de Campanhas de Coleta (Canais: WhatsApp, Totem, QR Code, Web)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS campanhas_coleta (
    id_campanha INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NOT NULL,
    titulo VARCHAR(120) NOT NULL,
    canal ENUM('WHATSAPP', 'TOTEM', 'QRCODE', 'LINK_WEB') NOT NULL DEFAULT 'LINK_WEB',
    codigo_slug VARCHAR(60) NOT NULL UNIQUE,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_campanhas_empresa
        FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa)
        ON DELETE CASCADE,
    INDEX idx_campanhas_empresa_ativa (id_empresa, ativa)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. Tabela de Avaliações (Núcleo de Triagem Inteligente e Cálculo de NPS)
-- Regra de negócio:
--   - Notas 4 e 5 (Promotores): redirecionado_google = TRUE, status_tratativa = 'NAO_APLICAVEL'
--   - Notas 1, 2 e 3 (Detratores): redirecionado_google = FALSE, status_tratativa = 'PENDENTE'
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS avaliacoes (
    id_avaliacao INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NOT NULL,
    id_profissional INT NULL,
    id_campanha INT NULL,
    nome_cliente VARCHAR(100) NULL,
    telefone_cliente VARCHAR(20) NULL,
    nota TINYINT NOT NULL,
    comentario_interno TEXT NULL,
    redirecionado_google BOOLEAN NOT NULL DEFAULT FALSE,
    status_tratativa ENUM('NAO_APLICAVEL', 'PENDENTE', 'RESOLVIDO') NOT NULL DEFAULT 'NAO_APLICAVEL',
    data_avaliacao TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolvido_em TIMESTAMP NULL,
    CONSTRAINT chk_avaliacoes_nota CHECK (nota BETWEEN 1 AND 5),
    CONSTRAINT fk_avaliacoes_empresa
        FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa)
        ON DELETE CASCADE,
    CONSTRAINT fk_avaliacoes_profissional
        FOREIGN KEY (id_profissional) REFERENCES profissionais(id_profissional)
        ON DELETE SET NULL,
    CONSTRAINT fk_avaliacoes_campanha
        FOREIGN KEY (id_campanha) REFERENCES campanhas_coleta(id_campanha)
        ON DELETE SET NULL,
    INDEX idx_avaliacoes_empresa_status_data (id_empresa, status_tratativa, data_avaliacao),
    INDEX idx_avaliacoes_empresa_nota (id_empresa, nota)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
