# Especificação Técnica - Sistema de Gestão de Prova Social e Reputação Local (TCC)

## 1. Visão Geral do Projeto
Sistema SaaS B2B voltado para negócios locais (clínicas, oficinas, comércios) com foco na gestão de reputação online (Google Meu Negócio) e métricas de satisfação (NPS).
O sistema realiza a triagem inteligente de avaliações pós-atendimento:
- **Promotores (Notas 4 e 5):** Direcionados para avaliar a empresa publicamente no Google Meu Negócio.
- **Detratores (Notas 1, 2 e 3):** Direcionados para um canal interno de ouvidoria privada, gerando alerta imediato para o gestor reverter a insatisfação antes que se torne uma crítica pública.

---

## 2. Stack Tecnológica Obrigatória
* **Back-end / API:** Python 3.11+ utilizando **FastAPI** (preferencial pela geração automática de documentação Swagger `/docs` para apresentação) ou Flask, com SQLAlchemy (ORM) e autenticação via **JWT (PyJWT / passlib)**.
* **Banco de Dados:** **MySQL 8.0+** (Modelagem relacional normalizada).
* **Front-end Web (Responsivo):** HTML5 semântico, CSS3 (Mobile-First, Flexbox/Grid, sem frameworks pesados obrigatórios ou usando Bootstrap/Tailwind via CDN se necessário) e JavaScript Vanilla (ES6+ com `fetch API`).
* **Aplicativo Mobile:** Android Nativo desenvolvido no **Android Studio** utilizando **Kotlin**, consumindo a API REST via **Retrofit2** e **Gson**.

---

## 3. Arquitetura e Regras de Negócio

### 3.1. Módulo Back-end (API RESTful em Python)
* Deve seguir o padrão REST com retorno em JSON e códigos HTTP semânticos (`200`, `201`, `400`, `401`, `404`).
* CORS habilitado para permitir requisições do Front-end Web e do Emulador/Dispositivo Android.
* **Endpoints Principais (MVP):**
  * `POST /api/auth/login` -> Retorna token JWT e dados do usuário/empresa.
  * `POST /api/empresas` -> Cadastro da empresa (integrado opcionalmente com ViaCEP no front) e link de review do Google.
  * `GET /api/dashboard/{id_empresa}` -> Retorna total de avaliações, média geral, cálculo de NPS (`% Promotores - % Detratores`) e lista de feedbacks pendentes.
  * `POST /api/avaliacoes` -> Endpoint público (usado pelo App Totem e Link Web). Recebe `id_empresa`, `nota` (1 a 5), `comentario` (opcional), `nome_cliente` (opcional), `telefone` (opcional).
    * *Regra de Negócio:* Se `nota >= 4`, define `redirecionado_google = True` e `status_tratativa = 'NAO_APLICAVEL'`. Se `nota <= 3`, define `redirecionado_google = False` e `status_tratativa = 'PENDENTE'`.
  * `PATCH /api/avaliacoes/{id_avaliacao}/resolver` -> Marca feedback negativo como `'RESOLVIDO'`.

### 3.2. Módulo Web Responsivo (Painel do Gestor e Recepção)
* **Tela de Login:** Autenticação via JWT armazenado no `localStorage`.
* **Dashboard Administrativo:** Cards com KPIs (Nota Média, Total de Avaliações, NPS) e tabela de reclamações internas com botão "Marcar como Resolvido".
* **Gerador de Link Pós-Atendimento (WhatsApp):** Formulário simples (Nome e WhatsApp do cliente) que gera um link direto `https://wa.me/55{telefone}?text={mensagem_codificada}` contendo o link da página pública de avaliação da empresa.
* **Página Pública de Avaliação (`avaliar.html`):** Tela responsiva mobile-first para clientes que recebem o link no WhatsApp.

### 3.3. Módulo Mobile (App Android em Kotlin)
* **Tela 1 - Login / Configuração do Dispositivo:** Autentica o gestor e vincula o aparelho à `id_empresa`.
* **Tela 2 - Modo Totem de Balcão (Coleta Presencial):**
  * Interface limpa com 5 botões/estrelas grandes para toque rápido no balcão.
  * Ao clicar em **4 ou 5 estrelas**: Exibe tela de agradecimento com um **QR Code** gerado dinamicamente apontando para o `link_google_review` da empresa.
  * Ao clicar em **1, 2 ou 3 estrelas**: Abre modal/tela solicitando um breve relato do problema e telefone para contato, enviando via `POST /api/avaliacoes`.
* **Tela 3 - Painel Rápido / Alertas do Gestor:** Lista as últimas avaliações negativas registradas no banco.

---

## 4. Schema do Banco de Dados (MySQL)

```sql
CREATE DATABASE IF NOT EXISTS reputacao_local_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE reputacao_local_db;

CREATE TABLE empresas (
    id_empresa INT AUTO_INCREMENT PRIMARY KEY,
    nome_fantasia VARCHAR(150) NOT NULL,
    cnpj VARCHAR(18) UNIQUE NOT NULL,
    link_google_review VARCHAR(500) NOT NULL,
    criado_em TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NOT NULL,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(150) UNIQUE NOT NULL,
    senha_hash VARCHAR(255) NOT NULL,
    perfil ENUM('ADMIN', 'ATENDENTE') DEFAULT 'ADMIN',
    FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa) ON DELETE CASCADE
);

CREATE TABLE avaliacoes (
    id_avaliacao INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NOT NULL,
    nome_cliente VARCHAR(100) NULL,
    telefone_cliente VARCHAR(20) NULL,
    nota TINYINT NOT NULL CHECK (nota BETWEEN 1 AND 5),
    comentario_interno TEXT NULL,
    redirecionado_google BOOLEAN DEFAULT FALSE,
    status_tratativa ENUM('NAO_APLICAVEL', 'PENDENTE', 'RESOLVIDO') DEFAULT 'NAO_APLICAVEL',
    data_avaliacao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_empresa) REFERENCES empresas(id_empresa) ON DELETE CASCADE
);
```

---

## 5. Diretrizes para Geração de Código (Instruções para as IAs)
1. **Clareza Acadêmica:** Escreva código limpo, bem estruturado e comentado em português, pois o código será avaliado por professores de Desenvolvimento de Sistemas.
2. **Sem Over-engineering:** Evite arquiteturas excessivamente complexas (como microsserviços ou Docker complexo). Priorize execução local simples (`uvicorn main:app --reload` para Python, abertura direta ou Live Server para HTML/JS, e emulador padrão do Android Studio).
3. **Estrutura de Pastas Sugerida:**
   * `/backend` (FastAPI, models, schemas, database.py, main.py)
   * `/frontend-web` (index.html, dashboard.html, avaliar.html, `/css`, `/js`)
   * `/mobile-android` (Projeto Kotlin Android Studio)