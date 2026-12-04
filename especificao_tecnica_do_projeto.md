# Especificação Técnica — Sistema de Gestão de Prova Social e Reputação Local (TCC)

## 1. Visão Geral do Projeto

Sistema SaaS B2B multi-tenant voltado para negócios locais (clínicas, oficinas, comércios e prestadores de serviço) com foco na gestão de reputação online (**Google Meu Negócio**), métricas de satisfação (**NPS adaptado para escala de 1 a 5 estrelas**) e **Ouvidoria Interna Privada**.

O sistema realiza a triagem inteligente de avaliações pós-atendimento:
* **Promotores (Notas 4 e 5):** direcionados para avaliar a empresa publicamente no Google Meu Negócio (`redirecionado_google = true`, `status_tratativa = 'NAO_APLICAVEL'`).
* **Detratores (Notas 1, 2 e 3):** direcionados para um canal interno de ouvidoria privada (`redirecionado_google = false`, `status_tratativa = 'PENDENTE'`), gerando alerta e protocolo `#ID` no painel do gestor para reversão da insatisfação antes que se torne crítica pública.

---

## 2. Stack Tecnológica

* **Back-end / API:** Python 3.11+ com **FastAPI** (documentação automática Swagger em `/docs`), **SQLAlchemy ORM**, autenticação **JWT (PyJWT, HS256, validade de 8 horas)** e hash de senhas com **bcrypt**.
* **Banco de Dados Oficial:** **SQLite 3 local (`reputacao_local.db`)**, configurável via `DB_PATH` no `.env`, com modelagem relacional normalizada em **5 tabelas**, integridade referencial ativada (`PRAGMA foreign_keys = ON`) e modo concorrente (`PRAGMA journal_mode = WAL`).
* **Front-end Web (Responsivo):** HTML5 semântico, CSS3 (Mobile-First, Flexbox/Grid, animações suaves com suporte a `prefers-reduced-motion`) e JavaScript Vanilla (ES6+ com `fetch API`), sem dependência de CDNs externas (gráficos SVG/CSS e gerador de QR Code locais).
* **Aplicativo Mobile:** Android Nativo desenvolvido no **Android Studio** utilizando **Kotlin** e **Jetpack Compose**, consumindo a API REST via **Retrofit2** + **Gson** e gerando QR Codes offline com **ZXing**.

---

## 3. Arquitetura, Segurança e Regras de Negócio

### 3.1. Módulo Back-end (API RESTful em Python / FastAPI)
* Retorno em JSON com códigos HTTP semânticos (`200`, `201`, `400`, `401`, `403`, `404`, `422`).
* CORS habilitado para comunicação com o Front-end Web (`http://127.0.0.1:5500`) e Emulador/Dispositivo Android (`http://10.0.2.2:8000`).
* **Isolamento Multi-Tenant e Controle de Acesso:**
  * Todas as rotas administrativas exigem `Authorization: Bearer <token>` via `obter_usuario_logado`.
  * O `id_empresa` e o `perfil` (`ADMIN` ou `ATENDENTE`) são extraídos exclusivamente do token JWT assinado — tentativas de acessar ou modificar recursos de outra empresa retornam **HTTP 403**, e ações exclusivas de administrador (ex.: editar dados da empresa, criar/remover usuários, excluir avaliações) exigem `perfil == 'ADMIN'`.
* **Principais Endpoints:**
  * **Autenticação e Conta (`/auth`):**
    * `POST /auth/registrar` *(pública)* -> Cria empresa + usuário `ADMIN` + 3 campanhas padrão (`whatsapp-pos-consulta`, `totem-recepcao`, `qrcode-balcao`) em transação única; retorna HTTP 201 com `access_token` e dados do usuário.
    * `POST /auth/login` *(pública)* -> Autentica e retorna token JWT (8h) e dados do usuário/empresa.
    * `GET /auth/me` *(Bearer)* -> Retorna os dados do usuário autenticado.
  * **Empresas e Métricas (`/empresas`):**
    * `GET /empresas/{id_empresa}/publico` *(pública)* -> Retorna `nome_fantasia`, `link_google_review`, profissionais ativos e dados da campanha (`?campanha=slug`).
    * `GET /empresas/listar` *(Bearer)* -> Lista apenas a empresa do usuário logado.
    * `GET /empresas/minha` *(Bearer)* -> Retorna dados completos da empresa autenticada.
    * `PUT /empresas/minha` *(Bearer / ADMIN)* -> Atualiza `nome_fantasia`, `link_google_review`, `cep`, `logradouro`, `cidade` e `uf`.
    * `GET /empresas/{id_empresa}/metricas` *(Bearer)* -> Retorna `total_avaliacoes`, `nota_media`, `total_promotores`, `total_detratores`, `percentual_promotores`, `percentual_detratores`, `nps`, `pendentes_tratativa`, `resolvidas_tratativa`, `distribuicao_notas`, além de `por_profissional`, `por_campanha` e `evolucao_diaria` (últimos 7 dias).
    * `DELETE /empresas/delete/{id}` *(Bearer / ADMIN)* -> Exclui a própria empresa.
  * **Avaliações e Ouvidoria (`/avaliacoes`):**
    * `POST /avaliacoes` *(pública)* -> Aplica triagem automática no servidor (`nota >= 4` -> Google; `nota <= 3` -> Ouvidoria `PENDENTE`).
    * `GET /avaliacoes/avaliacoes` *(Bearer)* -> Lista avaliações da empresa do token.
    * `GET /avaliacoes/negativas` *(Bearer)* -> Lista avaliações negativas (1–3★) com filtros `status` (`PENDENTE|RESOLVIDO|TODOS`), `busca`, `id_profissional` e `id_campanha`.
    * `PATCH /avaliacoes/{id_avaliacao}/resolver` *(Bearer)* -> Marca ouvidoria como `'RESOLVIDO'` gravando `resolvido_em`.
    * `DELETE /avaliacoes/delete/{id}` *(Bearer / ADMIN)* -> Exclui avaliação da própria empresa.
  * **Profissionais (`/profissional`):** `GET /profissional/profissionais`, `POST /profissional/`, `PATCH /profissional/{id}`, `DELETE /profissional/delete/{id}` *(todos Bearer + multi-tenant)*.
  * **Campanhas (`/campanha`):** `GET /campanha/campanhas`, `POST /campanha/`, `PATCH /campanha/{id}`, `DELETE /campanha/delete/{id}` *(todos Bearer + multi-tenant)*.
  * **Usuários (`/usuario`):** `GET /usuario/usuarios` *(Bearer)*; `POST /usuario/`, `PUT /usuario/update/{id}`, `DELETE /usuario/delete/{id}` *(Bearer / ADMIN + multi-tenant; bloqueia autoexclusão)*.

### 3.2. Módulo Web Responsivo (`frontend-web/`)
* **Portal de Acesso (`index.html`):** Abas **Entrar** (com botão de preenchimento rápido da conta demo) e **Criar Conta** (com máscara de CNPJ, busca automática de endereço por CEP via **ViaCEP** e criação completa via `POST /auth/registrar`). Sessão JWT armazenada em `localStorage`.
* **Dashboard Administrativo (`dashboard.html`) em 4 Abas:**
  * **Visão Geral:** KPI cards (NPS, Nota Média, Promotores, Pendentes), distribuição animada de estrelas, gráficos SVG/CSS offline (**Evolução 7 dias**, **Desempenho por Profissional**, **Por Canal/Campanha**), tabela de **Ouvidoria Interna** com busca textual, filtro por profissional e filtro por status (`Pendentes` / `Resolvidos` / `Todos`), botão "Marcar como Resolvido" e **Gerador de Link WhatsApp** (`https://wa.me/55{telefone}?text=...`) com seletor de campanha.
  * **Profissionais:** cadastro, ativação/desativação e exclusão de profissionais avaliados.
  * **Campanhas & QR Code:** criação e gestão de campanhas, cópia da URL pública e geração/impressão local de **QR Code** (sem CDN externa).
  * **Configurações & Equipe:** edição dinâmica dos dados da empresa e do `link_google_review` (`PUT /empresas/minha`), além da gestão de usuários da empresa.
* **Página Pública de Avaliação (`avaliar.html`):** Tela mobile-first com seleção de profissional, 5 estrelas interativas, redirecionamento com contagem regressiva para o Google (4–5★) ou formulário de ouvidoria interna com protocolo `#ID` (1–3★).
* **Pesquisa de Usabilidade (`usabilidade.html`):** Formulário pós-teste integrado para coleta de tempo, autonomia e notas (1 a 5) por tarefa executada.

### 3.3. Módulo Mobile (`app-android/`, Kotlin + Jetpack Compose)
* **Login / Cadastro (`LoginScreen.kt`):** Abas **Entrar** e **Criar Conta**, configuração da URL base da API (`http://10.0.2.2:8000/` no emulador ou IP local via Wi-Fi) e persistência de sessão em `SessionManager`.
* **Modo Totem de Balcão (`TotemScreen.kt`):**
  * Transições suaves com `AnimatedContent` entre seleção de estrelas, QR Code promotor e formulário de ouvidoria.
  * **4 ou 5 estrelas:** gera **QR Code offline** via **ZXing** apontando para o `link_google_review` da empresa, com retorno automático após 20 segundos.
  * **1, 2 ou 3 estrelas:** abre formulário rápido de ouvidoria interna, exibe protocolo e retorna automaticamente ao início em 5 segundos.
  * Botão discreto de cadeado no topo exigindo confirmação de senha (proteção LGPD) para abrir o painel administrativo.
* **Painel do Gestor (`GestorScreen.kt`):** Cards de NPS/métricas, busca rápida em tempo real por cliente/relato, chips de filtro (`Pendentes`, `Resolvidos`, `Todos`) e baixa direta das pendências.

---

## 4. Schema do Banco de Dados (SQLite Local — 5 Tabelas Relacionais)

A persistência oficial utiliza SQLite 3 (`reputacao_local.db`) com `PRAGMA foreign_keys = ON;` e `PRAGMA journal_mode = WAL;`:

```sql
PRAGMA foreign_keys = ON;

-- 1. Empresas (Tenants do SaaS B2B)
CREATE TABLE IF NOT EXISTS empresas (
    id_empresa INTEGER PRIMARY KEY AUTOINCREMENT,
    nome_fantasia TEXT NOT NULL,
    cnpj TEXT NOT NULL UNIQUE,
    link_google_review TEXT NOT NULL,
    cep TEXT,
    logradouro TEXT,
    cidade TEXT,
    uf TEXT,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Usuários (Gestores e Atendentes vinculados à empresa)
CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario INTEGER PRIMARY KEY AUTOINCREMENT,
    id_empresa INTEGER NOT NULL,
    nome TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    senha_hash TEXT NOT NULL,
    perfil TEXT NOT NULL DEFAULT 'ADMIN' CHECK (perfil IN ('ADMIN', 'ATENDENTE')),
    ativo INTEGER NOT NULL DEFAULT 1 CHECK (ativo IN (0, 1)),
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa) ON DELETE CASCADE
);

-- 3. Profissionais (Atendentes, médicos, consultores avaliados)
CREATE TABLE IF NOT EXISTS profissionais (
    id_profissional INTEGER PRIMARY KEY AUTOINCREMENT,
    id_empresa INTEGER NOT NULL,
    nome TEXT NOT NULL,
    cargo_especialidade TEXT,
    ativo INTEGER NOT NULL DEFAULT 1 CHECK (ativo IN (0, 1)),
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa) ON DELETE CASCADE
);

-- 4. Campanhas de Coleta (Canais: WhatsApp, Totem, QR Code, Web)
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

-- 5. Avaliações (Núcleo de Triagem Inteligente e Cálculo de NPS)
CREATE TABLE IF NOT EXISTS avaliacoes (
    id_avaliacao INTEGER PRIMARY KEY AUTOINCREMENT,
    id_empresa INTEGER NOT NULL,
    id_profissional INTEGER,
    id_campanha INTEGER,
    nome_cliente TEXT,
    telefone_cliente TEXT,
    nota INTEGER NOT NULL CHECK (nota BETWEEN 1 AND 5),
    comentario_interno TEXT,
    redirecionado_google INTEGER NOT NULL DEFAULT 0 CHECK (redirecionado_google IN (0, 1)),
    status_tratativa TEXT NOT NULL DEFAULT 'NAO_APLICAVEL' CHECK (status_tratativa IN ('NAO_APLICAVEL', 'PENDENTE', 'RESOLVIDO')),
    data_avaliacao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolvido_em DATETIME,
    FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa) ON DELETE CASCADE,
    FOREIGN KEY (id_profissional) REFERENCES profissionais(id_profissional) ON DELETE SET NULL,
    FOREIGN KEY (id_campanha) REFERENCES campanhas_coleta(id_campanha) ON DELETE SET NULL
);
```

---

## 5. Diretrizes de Execução e Testes

1. **Execução Local Simples:** Sem necessidade de Docker ou servidor de banco externo. Copie `.env.example` para `.env` e execute `python app.py` na raiz para subir simultaneamente a API (`:8000`) e o Front-end Web (`:5500`).
2. **Testes Automatizados:**
   * **Back-end Python (`executar_testes_unitarios.py`):** utiliza `unittest` com banco SQLite temporário isolado (`DB_PATH` temporário, sem alterar `reputacao_local.db`), cobrindo `TU-01` (bcrypt/JWT), `TU-02` (triagem 4–5 vs 1–3), `TU-03` (faixa 1..5 e sanitização), `TU-04` (NPS e média), `TU-07` (`POST /auth/registrar` + `GET /auth/me`), `TU-08` (bloqueio 401/403 multi-tenant) e `TU-09` (CRUD completo e filtros de busca).
   * **Android Kotlin (`app-android/`):** `.\gradlew.bat testDebugUnitTest` cobrindo `TU-06` (matriz ZXing, formatação de data ISO->BR e normalização de URL base).
