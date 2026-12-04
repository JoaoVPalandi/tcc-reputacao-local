# Roteiro e Script de Fala — Pré-Banca TCC

**Projeto:** Sistema de Gestão de Prova Social e Reputação Local (Triagem Inteligente de NPS)  
**Duração sugerida:** 10 a 12 minutos (3 min de slides + 7 a 9 min de demonstração ao vivo)

---

## 1. Precisa de Apresentação (Slides) ou Só Mostrar o Projeto?

**O ideal é fazer uma apresentação curta de 5 a 6 slides (no máximo 3 minutos) antes de abrir o sistema ao vivo.**

Por quê?
* **Mostra organização:** professores de TCC avaliam se você entendeu o **problema de negócio**, não só o código.
* **Serve de rede de segurança:** se o projetor ou o emulador demorarem alguns segundos, os slides já garantem a explicação da arquitetura, das regras de negócio e das 5 tabelas do banco.
* **Mantém o foco no sistema:** não faça 20 slides cheios de texto. Use slides visuais e rápidos, e gaste **70% do tempo mostrando tudo funcionando na prática**.

### Estrutura dos 6 Slides Rápidos

1. **Slide 1 — Capa:** Título do TCC, nomes dos integrantes, curso e orientador.
2. **Slide 2 — O Problema:**
   * Negócios locais dependem da nota no Google Meu Negócio.
   * Clientes felizes raramente lembram de avaliar.
   * Clientes insatisfeitos reclamam em público antes de o gestor saber.
3. **Slide 3 — A Solução (Triagem Inteligente):**
   * Esquema visual simples: **Nota 4 ou 5** -> Google Meu Negócio | **Nota 1, 2 ou 3** -> Ouvidoria Interna Privada.
4. **Slide 4 — Tecnologias e Arquitetura:**
   * Back-end: Python + FastAPI + SQLAlchemy + JWT (HS256) + bcrypt.
   * Banco de Dados: **SQLite local (`reputacao_local.db`)** — 5 tabelas relacionais com `PRAGMA foreign_keys = ON` e `journal_mode = WAL`.
   * Front-end Web: HTML5, CSS3 e JavaScript Vanilla (`fetch API`), sem dependência de CDN externa.
   * App Mobile: Android Nativo em Kotlin (Jetpack Compose + Retrofit2 + ZXing).
5. **Slide 5 — Modelagem do Banco (5 Tabelas):**
   * `empresas` -> `usuarios` -> `profissionais` -> `campanhas_coleta` -> `avaliacoes`.
6. **Slide 6 — Demonstração ao Vivo:**
   * *"Agora vamos mostrar o sistema rodando de ponta a ponta."*

---

## 2. Checklist 5 Minutos Antes de Começar

1. Abra um terminal na raiz do projeto (`tcc-reputação-local`) e rode:
   ```powershell
   python app.py
   ```
   *(Se quiser validar os testes antes da apresentação, rode `python executar_testes_unitarios.py`.)*
2. Deixe abertas no navegador estas **4 abas**:
   * **Aba 1 (Swagger):** `http://127.0.0.1:8000/docs`
   * **Aba 2 (Portal Web — Login / Criar Conta):** `http://127.0.0.1:5500/index.html`
   * **Aba 3 (Tela Pública Web):** `http://127.0.0.1:5500/avaliar.html?empresa=1&campanha=whatsapp-pos-consulta`
   * **Aba 4 (Pesquisa de Usabilidade — opcional para mencionar no final):** `http://127.0.0.1:5500/usabilidade.html`
3. Deixe o **Emulador Android** já aberto no Android Studio na tela de Login (`admin@sorrisopleno.com.br` / `admin123`, ou usando o botão rápido de conta demo).
4. Deixe o **VS Code** aberto com `database/schema.sql` e `app/database.py` caso algum professor peça para ver o SQLite, as chaves estrangeiras ou a estrutura das pastas.

---

## 3. Fala Pronta — Parte por Parte

> Dica: não leia como um robô; use os textos abaixo como guia natural enquanto aponta e clica nas telas.

---

### Parte 1: Abertura e Problema (Slide 1 e Slide 2)

**O que mostrar:** Slide 1 -> Slide 2.

**O que falar:**
> *"Boa noite professores. Hoje vamos apresentar a pré-banca do nosso TCC, um Sistema de Gestão de Prova Social e Reputação Local.*
> *O problema que observamos no mercado é bem comum em clínicas, oficinas e comércios de bairro: hoje a decisão de um novo cliente ir ou não até o local depende muito das estrelas no Google Meu Negócio. Só que, na prática, o cliente bem atendido vai embora satisfeito e esquece de avaliar, enquanto o cliente que teve algum imprevisto publica uma nota baixa direto no Google, muitas vezes antes mesmo de o dono da empresa saber que existiu um problema."*

---

### Parte 2: A Solução e Regra de Negócio (Slide 3)

**O que mostrar:** Slide 3.

**O que falar:**
> *"Para resolver isso, desenvolvemos um sistema SaaS B2B que faz uma triagem inteligente logo após o atendimento, seja por um link enviado no WhatsApp, um QR Code impresso ou um tablet/celular em modo Totem no balcão.*
> *Quando o cliente dá uma nota **4 ou 5**, o sistema identifica esse cliente como **Promotor**, registra a nota no nosso banco e direciona ele para avaliar publicamente no Google Meu Negócio.*
> *Já quando o cliente dá nota **1, 2 ou 3**, ele entra na nossa **Ouvidoria Interna Privada**: o sistema não manda para o Google, pede um breve relato do ocorrido e gera imediatamente uma pendência com protocolo no painel do gestor para que ele consiga entrar em contato e reverter a insatisfação internamente."*

---

### Parte 3: Arquitetura e Banco de Dados SQLite Local (Slide 4 e Slide 5)

**O que mostrar:** Slide 4 -> Slide 5 (e, se quiser, mostrar rapidamente `database/schema.sql` no VS Code).

**O que falar:**
> *"Na parte técnica, centralizamos toda a regra de negócio em uma API REST feita em **Python com FastAPI** e **SQLAlchemy**, que atende ao mesmo tempo o nosso **Front-end Web** (HTML5, CSS3 e JavaScript puro) e o nosso **Aplicativo Android nativo** desenvolvido em **Kotlin com Jetpack Compose e Retrofit2**.*
> *Adotamos oficialmente o **SQLite local (`reputacao_local.db`)** com modelagem relacional normalizada em **5 tabelas**: `empresas`, `usuarios`, `profissionais`, `campanhas_coleta` e `avaliacoes`. Ativamos explicitamente `PRAGMA foreign_keys = ON` para garantir integridade referencial entre todas as chaves estrangeiras e `PRAGMA journal_mode = WAL` para suportar leituras e escritas concorrentes entre o painel web e o aplicativo Android sem precisar de servidor externo nesta fase de MVP e pré-banca."*

---

### Parte 4: Back-end e Documentação Swagger (Aba 1)

**O que mostrar:** Troque para a **Aba 1** (`http://127.0.0.1:8000/docs`). Role rapidamente pelas rotas.

**O que falar:**
> *"Partindo agora para o sistema funcionando de verdade: aqui temos a documentação automática gerada pelo FastAPI no Swagger.*
> *Temos a rota `POST /auth/registrar` para criação completa de conta de novas empresas, e todas as rotas administrativas — empresas, métricas, profissionais, campanhas, usuários e ouvidoria — são protegidas com **autenticação JWT (Bearer Token)** e senha com hash `bcrypt`. A API sempre valida o `id_empresa` do token e o perfil `ADMIN`, devolvendo HTTP 403 em qualquer tentativa de acesso cruzado entre empresas.*
> *Já a rota `POST /avaliacoes` é pública para receber os votos da web e do totem, aplicando a triagem diretamente no servidor: notas 4 e 5 gravam `redirecionado_google = true` e status `NAO_APLICAVEL`; notas 1 a 3 gravam `redirecionado_google = false` e status `PENDENTE`."*

---

### Parte 5: Criação de Conta + Painel Web Completo (Aba 2)

**O que mostrar e fazer:**
1. Na **Aba 2** (`http://127.0.0.1:5500/index.html`), mostre rapidamente a aba **Criar Conta** (digite um CEP como `01310-100` para demonstrar o preenchimento automático via **ViaCEP** e explique que o envio cria empresa + gestor `ADMIN` + 3 campanhas padrão via `POST /auth/registrar`).
2. Em seguida, alterne para a aba **Entrar**, clique em **"Preencher conta demo"** (`admin@sorrisopleno.com.br` / `admin123`) e entre no Dashboard da *Clínica Odontológica Sorriso Pleno*.
3. Na aba **Visão Geral**: aponte os cards de KPI (NPS, Nota Média, Promotores, Pendentes), a distribuição de notas, os **gráficos de evolução dos últimos 7 dias, por profissional e por canal**, o campo de **busca** e filtro por profissional na Ouvidoria, e o **Gerador de Link WhatsApp**.
4. Clique brevemente em **Profissionais** e depois em **Campanhas & QR Code** (mostre o QR Code gerado localmente para impressão/balcão).
5. Clique em **Configurações & Equipe**, mostre o campo **Link do Google Review** (`PUT /empresas/minha`), altere ou confirme o link ao vivo e salve para demonstrar que ele é dinâmico no banco.

**O que falar:**
> *"Aqui no portal web, qualquer empresa nova já consegue criar sua conta na hora pela aba **Criar Conta** — inclusive com busca automática de endereço pelo CEP via ViaCEP. Ao finalizar, o back-end cria em transação única a empresa, o usuário administrador e 3 campanhas padrão.*
> *Entrando agora com a nossa clínica de demonstração, a **Sorriso Pleno**, vemos o painel em 4 abas: na **Visão Geral** temos o NPS calculado na escala de 1 a 5 estrelas, a nota média, os gráficos locais de evolução dos últimos 7 dias, desempenho por profissional e por canal, além da tabela de ouvidoria com busca textual e filtro por profissional.*
> *Nas abas seguintes, o próprio gestor cadastra **Profissionais**, gera **Campanhas com QR Code local** pronto para imprimir e, em **Configurações & Equipe**, consegue editar dinamicamente o link do Google Review da empresa (`PUT /empresas/minha`) sem mexer em nenhuma linha de código."*

---

### Parte 6: Simulação Web ao Vivo — Promotor e Detrator (Aba 3 -> Aba 2)

**O que mostrar e fazer:**
1. Troque para a **Aba 3** (`avaliar.html?empresa=1&campanha=whatsapp-pos-consulta`).
2. Selecione um profissional (ex.: *Dra. Camila Duarte*) e clique em **5 estrelas**.
3. Volte rapidamente à aba, aperte **F5** (recarregar), selecione um profissional e clique em **2 estrelas**.
4. Escreva: *"Demora de 30 minutos na recepção"*, preencha um nome e envie.
5. Volte para a **Aba 2** (`dashboard.html`), clique em **Atualizar** e depois clique em **Marcar como Resolvido** na nova reclamação.

**O que falar durante os cliques:**
> *"Vamos simular o cliente recebendo esse link no celular:*
> *(Clica em 5 estrelas)* *Quando o cliente avalia com **5 estrelas**, a API grava a nota positiva e o site já agradece e redireciona automaticamente para o link do Google Meu Negócio cadastrado nas configurações da clínica.*
> *(Recarrega com F5 e clica em 2 estrelas)* *Agora, se outro cliente teve um problema e escolhe **2 estrelas**, ele não é enviado para o Google. O sistema abre na hora o canal de Ouvidoria Interna.* *(Preenche e envia)* *Ele recebe um número de protocolo e o relato vai direto para o nosso banco.*
> *(Volta no Dashboard e clica em Atualizar)* *Aqui no painel do gestor, ao atualizar, a avaliação recém-enviada já aparece no topo da tabela e o cálculo do NPS e os gráficos são recalculados na hora. Quando o gestor entra em contato com esse paciente e resolve o problema, ele clica em **Marcar como Resolvido** — e o indicador de pendências já diminui automaticamente."*

---

### Parte 7: Aplicativo Android em Kotlin — Login/Cadastro, Modo Totem e Gestor (Emulador)

**O que mostrar e fazer:**
1. Mostre a tela de **Login** no Emulador Android (mostre que há também a aba **Criar Conta**, clique rapidamente em *"Configurar URL da API"* para mostrar `http://10.0.2.2:8000/`, feche e use as credenciais demo para entrar em **Modo Totem**).
2. No Totem, toque em **5 estrelas** -> mostre o **QR Code** gerado na tela -> clique em **"Testar link no navegador"** -> volte para o app e clique em **"Concluir / Nova Avaliação"**.
3. Toque em **1 estrela** -> preencha um relato curto e envie -> mostre a confirmação com protocolo.
4. Toque no **ícone de cadeado** no canto superior direito -> digite `admin123` -> abra o **Painel do Gestor** no Android e mostre a **busca rápida** e os filtros de status.

**O que falar durante os cliques:**
> *"Por fim, temos o aplicativo Android nativo em Kotlin com Jetpack Compose, consumindo exatamente a mesma API via Retrofit2.*
> *Na tela inicial também é possível entrar ou criar uma conta nova, além de configurar a URL do servidor para facilitar o teste tanto no emulador quanto em um celular físico via Wi-Fi.*
> *Entrando no **Modo Totem de Balcão**, o cliente toca direto nas estrelas.*
> *(Clica em 5 estrelas)* *Para notas 4 ou 5, como no balcão o cliente está na frente de um tablet da empresa, em vez de abrir a conta Google da loja, o app gera **offline na hora um QR Code** usando a biblioteca ZXing apontando para o link de review cadastrado para a empresa. O cliente lê com o próprio celular e a tela volta ao início sozinha após 20 segundos.*
> *(Clica em 1 estrela e envia)* *Para notas de 1 a 3, abre o formulário da ouvidoria direto no app, gerando protocolo e voltando ao início em 5 segundos.*
> *(Toca no cadeado e digita a senha)* *Um cuidado importante de usabilidade e **LGPD** que tivemos no totem: se houvesse um botão aberto para o painel do gestor, qualquer cliente no balcão veria reclamações e telefones de outros clientes. Por isso colocamos esse cadeado discreto exigindo confirmação de senha para entrar no **Painel do Gestor**, onde o responsável acompanha o NPS, filtra ou pesquisa relatos e dá baixa nas pendências pelo próprio celular."*

---

### Parte 8: Encerramento, Usabilidade e Testes Automatizados (Slide 6 ou Aba 4)

**O que falar:**
> *"Além do fluxo funcional completo, integramos ao portal uma **Pesquisa de Usabilidade (`usabilidade.html`)** para avaliar facilidade de uso e autonomia dos participantes, e cobrimos as regras críticas de segurança, triagem, cálculo de NPS e CRUD multi-tenant com **testes unitários automatizados** em Python (`executar_testes_unitarios.py`, em banco SQLite temporário isolado) e em Kotlin via Gradle (`testDebugUnitTest`).*
> *Entregamos para a pré-banca toda a base funcional integrada: persistência relacional SQLite com integridade referencial, API FastAPI com cadastro de contas e isolamento multi-tenant via JWT, painel web completo e aplicativo Android nativo. Muito obrigado, estamos abertos às perguntas da banca."*

---

## 4. Respostas Rápidas para Perguntas da Banca

1. **"Por que não enviam a avaliação direto para o Google pela API do Google?"**
   * *Resposta:* O Google não libera API pública para terceiros postarem avaliações em nome de clientes, justamente para evitar avaliações falsas ou automatizadas. O fluxo padrão e permitido é redirecionar o cliente satisfeito para o link oficial de review (ou QR Code) do estabelecimento.
2. **"No NPS tradicional a escala é de 0 a 10 com zona neutra. Por que aqui 1 a 3 é detrator?"**
   * *Resposta:* Adaptamos a métrica para a escala de 1 a 5 estrelas por ser o padrão visual mais intuitivo e rápido para celular e totem de balcão. Nessa regra de negócio, apenas notas 4 e 5 são consideradas promotoras; qualquer nota de 1 a 3 indica ponto de melhoria e vai para a ouvidoria interna.
3. **"Como vocês garantem que uma empresa não veja dados de outra empresa?"**
   * *Resposta:* Trabalhamos com isolamento multi-tenant pela chave `id_empresa`. Quando o usuário faz login ou cria a conta, o `id_empresa` e o `perfil` vêm assinados dentro do token JWT, e todas as rotas administrativas validam esse vínculo antes de consultar, criar, atualizar ou excluir registros (retornando HTTP 401 sem token ou HTTP 403 em tentativa cruzada/sem permissão de `ADMIN`).
4. **"O link do Google no QR Code é fixo ou pode ser alterado pelo cliente?"**
   * *Resposta:* Ele é 100% dinâmico por empresa no banco de dados (`link_google_review`). Na criação da conta o gestor já informa o link e, a qualquer momento, pode atualizá-lo ao vivo na aba **Configurações & Equipe** do Painel Web (`PUT /empresas/minha`), refletindo imediatamente na tela pública e no QR Code do Totem Android sem alterar código.
5. **"Por que vocês escolheram SQLite local em vez de um servidor MySQL/PostgreSQL neste momento?"**
   * *Resposta:* Para o MVP e a apresentação da pré-banca, o **SQLite local (`reputacao_local.db`)** elimina dependências de infraestrutura externa (instalação de daemon ou Docker na máquina da banca) mantendo persistência ACID em arquivo único. Além disso, ativamos `PRAGMA foreign_keys = ON` para garantir a mesma integridade referencial entre as 5 tabelas relacionais e `PRAGMA journal_mode = WAL` para suportar concorrência entre Web e Android. Como todo o acesso usa **SQLAlchemy ORM**, uma eventual migração futura para PostgreSQL ou MySQL em produção exige apenas alterar a string de conexão no `.env`.
