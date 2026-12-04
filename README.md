# Sistema de Gestão de Prova Social e Reputação Local (TCC)

Projeto SaaS B2B voltado para negócios locais (clínicas, oficinas, comércios e prestadores de serviço) para gestão de reputação online (**Google Meu Negócio**), cálculo de **NPS (escala 1–5 estrelas)** e **Ouvidoria Interna Privada** com isolamento multi-tenant.

## Arquitetura e Persistência

* **Back-end (API REST):** Python 3.11+ com **FastAPI**, **SQLAlchemy 2**, **PyJWT (HS256, 8h)** e **bcrypt**.
* **Banco de Dados Oficial:** **100% SQLite local** (`reputacao_local.db`), configurado com `PRAGMA foreign_keys = ON` (integridade referencial) e `PRAGMA journal_mode = WAL` (leituras e gravações concorrentes), sem dependência de servidor MySQL externo.
* **Front-end Web:** HTML5, CSS3 e JavaScript Vanilla (`fetch API`), sem dependência de CDNs externas (gráficos SVG/CSS e gerador de QR Code locais).
* **App Mobile Android:** Kotlin nativo com **Jetpack Compose**, **Retrofit2** e **ZXing** (Modo Totem + Painel do Gestor).

## Estrutura do Projeto

```text
tcc-reputação-local/
├── app/
│   ├── database.py               # Conexão oficial SQLite local (DB_PATH, foreign_keys=ON, WAL)
│   ├── main.py                   # Inicialização da API FastAPI e carga de dados demo
│   ├── model/                    # 5 modelos relacionais (empresa, usuario, profissional, campanha, avaliacao)
│   ├── schema/                   # Schemas Pydantic de validação de entrada/saída
│   └── route/                    # Rotas REST (auth, empresa, avaliacao, profissional, campanha, usuario)
├── database/
│   ├── schema.sql                # DDL oficial em sintaxe SQLite (5 tabelas + índices + constraints)
│   └── seed.sql                  # Carga inicial de demonstração (Clínica Odontológica Sorriso Pleno)
├── frontend-web/
│   ├── index.html                # Login e Criação de Conta (com busca automática de CEP via ViaCEP)
│   ├── dashboard.html            # Painel do Gestor (Visão Geral, Profissionais, Campanhas & QR Code, Configurações)
│   ├── avaliar.html              # Página pública de avaliação pós-atendimento (triagem 4-5★ vs 1-3★)
│   ├── usabilidade.html          # Pesquisa de Usabilidade integrada ao sistema
│   ├── css/                      # Folhas de estilo (base, auth, dashboard, avaliar, usabilidade)
│   └── js/                       # Lógica cliente (api, auth, dashboard, avaliar, usabilidade, qrcode)
├── app-android/                  # Aplicativo Android em Kotlin (Login/Cadastro, Modo Totem e Painel Gestor)
├── docs/                         # Documentação e plano de testes do TCC
├── app.py                        # Inicializador único (sobe API FastAPI :8000 + Front-end Web :5500)
├── executar_testes_unitarios.py  # Suíte Python unittest (TU-01 a TU-04 e TU-07 a TU-09)
├── .env.example                  # Modelo de variáveis de ambiente (DB_PATH e JWT_SECRET)
├── .gitignore                    # Regras de exclusão (*.db, *.db-wal, .env, caches, etc.)
└── requirements.txt              # Dependências Python
```

## Principais Funcionalidades

1. **Cadastro Completo de Conta (`POST /auth/registrar`):**
   * Disponível no Portal Web (`index.html`, aba **Criar Conta** com máscara de CNPJ e preenchimento automático de endereço via **ViaCEP**) e no App Android (`LoginScreen.kt`).
   * Cria em transação única: a **empresa**, o usuário gestor **`ADMIN`** e **3 campanhas padrão** (`whatsapp-pos-consulta`, `totem-recepcao`, `qrcode-balcao`), já autenticando com token JWT.
2. **Triagem Inteligente de Avaliações (`POST /avaliacoes`):**
   * **Notas 4 e 5 (Promotores):** registra `redirecionado_google = true`, `status_tratativa = 'NAO_APLICAVEL'` e direciona o cliente para o link oficial da empresa no Google Meu Negócio (redirecionamento web ou **QR Code offline** no Totem Android).
   * **Notas 1, 2 e 3 (Detratores):** registra `redirecionado_google = false`, `status_tratativa = 'PENDENTE'` e abre a **Ouvidoria Interna Privada**, gerando protocolo `#ID` para tratativa do gestor.
3. **Dashboard Corporativo em 4 Abas (`dashboard.html`):**
   * **Visão Geral:** cards de KPI (NPS, Nota Média, Promotores, Ouvidorias Pendentes), distribuição por estrelas, gráficos locais de **evolução dos últimos 7 dias**, **desempenho por profissional** e **por canal/campanha**, tabela de ouvidoria com **busca textual**, **filtro por profissional** e **status**, além do **Gerador de Link Pós-Atendimento WhatsApp**.
   * **Profissionais:** cadastro, listagem, ativação/inativação (`PATCH /profissional/{id}`) e exclusão.
   * **Campanhas & QR Code:** criação e gestão de campanhas de coleta, cópia rápida da URL pública e geração/impressão local de QR Code.
   * **Configurações & Equipe:** edição dinâmica dos dados da empresa e do `link_google_review` (`PUT /empresas/minha`), além da gestão de usuários (`ADMIN` / `ATENDENTE`).
4. **Segurança e Isolamento Multi-Tenant:**
   * Todas as rotas administrativas exigem `Authorization: Bearer <token>` e validam o `id_empresa` (e perfil `ADMIN` quando aplicável), retornando `401`/`403` em acessos indevidos entre empresas.
5. **Pesquisa de Usabilidade Integrada (`usabilidade.html`):**
   * Formulário pós-teste em escala de 1 a 5 acoplado ao portal web para coleta de métricas de facilidade de uso, tempo de execução e autonomia dos participantes.
6. **Aplicativo Android Nativo (`app-android/`):**
   * Vinculação por Login ou Criação de Conta, **Modo Totem** para balcão (com QR Code ZXing offline para notas 4–5 e ouvidoria para 1–3) e **Painel do Gestor** protegido por senha (LGPD) com busca rápida e baixa de pendências.

## Tabela de Rotas da API

| Método | Rota | Autenticação | Descrição |
| :--- | :--- | :--- | :--- |
| `GET` | `/health` | Pública | Verificação de saúde da API |
| `POST` | `/auth/login` | Pública | Autentica usuário e retorna token JWT (8h) e dados da empresa |
| `POST` | `/auth/registrar` | Pública | Cria empresa, usuário `ADMIN` e 3 campanhas padrão |
| `GET` | `/auth/me` | Bearer | Retorna os dados do usuário autenticado pelo token |
| `GET` | `/empresas/{id_empresa}/publico` | Pública | Dados públicos da empresa, profissionais ativos e campanha (`?campanha=slug`) |
| `GET` | `/empresas/listar` | Bearer | Lista apenas a empresa vinculada ao usuário autenticado |
| `GET` | `/empresas/minha` | Bearer | Retorna os dados completos da empresa do usuário logado |
| `PUT` | `/empresas/minha` | Bearer (`ADMIN`) | Atualiza dados cadastrais e `link_google_review` da empresa |
| `GET` | `/empresas/{id_empresa}/metricas` | Bearer | KPIs, NPS, distribuição, `por_profissional`, `por_campanha` e `evolucao_diaria` |
| `DELETE` | `/empresas/delete/{id}` | Bearer (`ADMIN`) | Exclui a própria empresa |
| `POST` | `/avaliacoes` | Pública | Registra avaliação e executa triagem (4–5★ Google / 1–3★ Ouvidoria) |
| `GET` | `/avaliacoes/avaliacoes` | Bearer | Lista avaliações da empresa do usuário autenticado |
| `GET` | `/avaliacoes/negativas` | Bearer | Lista ouvidorias (1–3★) com filtros `status`, `busca`, `id_profissional` e `id_campanha` |
| `PATCH` | `/avaliacoes/{id_avaliacao}/resolver` | Bearer | Marca ouvidoria pendente como `RESOLVIDO` |
| `DELETE` | `/avaliacoes/delete/{id}` | Bearer (`ADMIN`) | Exclui avaliação pertencente à empresa do gestor |
| `GET` | `/profissional/profissionais` | Bearer | Lista profissionais da empresa |
| `POST` | `/profissional/` | Bearer | Cadastra novo profissional na empresa |
| `PATCH` | `/profissional/{id}` | Bearer | Atualiza nome, especialidade ou status `ativo` do profissional |
| `DELETE` | `/profissional/delete/{id}` | Bearer | Remove profissional da empresa |
| `GET` | `/campanha/campanhas` | Bearer | Lista campanhas de coleta da empresa |
| `POST` | `/campanha/` | Bearer | Cadastra campanha (gera `codigo_slug` único se omitido) |
| `PATCH` | `/campanha/{id}` | Bearer | Atualiza título, canal ou status `ativa` da campanha |
| `DELETE` | `/campanha/delete/{id}` | Bearer | Remove campanha da empresa |
| `GET` | `/usuario/usuarios` | Bearer | Lista usuários da empresa |
| `POST` | `/usuario/` | Bearer (`ADMIN`) | Cadastra novo usuário (`ADMIN` ou `ATENDENTE`) na empresa |
| `PUT` | `/usuario/update/{id}` | Bearer (`ADMIN`) | Atualiza dados e senha de usuário da empresa |
| `DELETE` | `/usuario/delete/{id}` | Bearer (`ADMIN`) | Remove usuário da empresa (bloqueia autoexclusão) |

## Configuração e Execução

1. **Configurar variáveis de ambiente** (copie o modelo para `.env` na raiz):

   ```powershell
   Copy-Item .env.example .env
   ```

   Principais variáveis em `.env`:
   * `DB_PATH=./reputacao_local.db` — caminho do banco SQLite local oficial.
   * `JWT_SECRET=...` — chave secreta para assinatura dos tokens JWT.

2. **Instalar dependências (se necessário):**

   ```powershell
   pip install -r requirements.txt
   ```

3. **Iniciar o sistema completo (API + Front-end Web):**

   ```powershell
   python app.py
   ```

   * **API / Swagger:** `http://127.0.0.1:8000/docs`
   * **Painel Web (Login / Criar Conta):** `http://127.0.0.1:5500/index.html`
   * **Avaliação Pública:** `http://127.0.0.1:5500/avaliar.html?empresa=1`
   * **Pesquisa de Usabilidade:** `http://127.0.0.1:5500/usabilidade.html`
   * **Login demo:** `admin@sorrisopleno.com.br` / `admin123`
   * **App Android:** abra a pasta `app-android/` no Android Studio e clique em **Run** (`▶`) (emulador aponta para `http://10.0.2.2:8000/`).

## Testes Automatizados

* **Testes Unitários do Back-end (Python `unittest` em SQLite temporário isolado — `TU-01` a `TU-04` e `TU-07` a `TU-09`):**

  ```powershell
  python executar_testes_unitarios.py
  ```

  *(Caso utilize o ambiente virtual do projeto: `.venv\Scripts\python.exe executar_testes_unitarios.py`)*

* **Testes Unitários do App Android (Kotlin / JUnit via Gradle — `TU-06`):**

  ```powershell
  cd app-android
  .\gradlew.bat testDebugUnitTest
  ```
