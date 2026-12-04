/**
 * Painel Administrativo do Gestor (`dashboard.html`).
 * Gerencia Visão Geral (KPIs, gráficos SVG/CSS, Ouvidoria, WhatsApp),
 * Profissionais, Campanhas & QR Code offline, Configurações da Empresa e Equipe.
 */

function classificarZonaNps(nps, total) {
  if (total === 0) return { texto: "Sem dados", classe: "badge-neutro" };
  if (nps >= 75) return { texto: "Excelência", classe: "badge-resolvido" };
  if (nps >= 50) return { texto: "Qualidade", classe: "badge-resolvido" };
  if (nps >= 0) return { texto: "Aperfeiçoamento", classe: "badge-aviso" };
  return { texto: "Zona Crítica", classe: "badge-pendente" };
}

document.addEventListener("DOMContentLoaded", () => {
  const token = getToken();
  const usuario = getUsuario();

  if (!token || !usuario) {
    limparSessao();
    window.location.href = "index.html";
    return;
  }

  // Estado do painel
  let statusFiltroAtual = "PENDENTE";
  let buscaAtual = "";
  let profissionalFiltroAtual = "";
  let profissionaisCache = [];
  let campanhasCache = [];
  let qrModalAtual = { url: "", titulo: "", svg: "" };

  // Cabeçalho e navegação
  const headerEmpresa = document.getElementById("header-empresa");
  const headerUsuario = document.getElementById("header-usuario");
  const linkTelaAvaliacao = document.getElementById("link-tela-avaliacao");
  const btnSair = document.getElementById("btn-sair");
  const alertaDashboard = document.getElementById("alerta-dashboard");
  const dashTabs = document.querySelectorAll(".dash-tab");
  const paineis = {
    "visao-geral": document.getElementById("painel-visao-geral"),
    profissionais: document.getElementById("painel-profissionais"),
    campanhas: document.getElementById("painel-campanhas"),
    configuracoes: document.getElementById("painel-configuracoes"),
  };

  // KPIs e gráficos
  const kpiNpsValor = document.getElementById("kpi-nps-valor");
  const kpiNpsZona = document.getElementById("kpi-nps-zona");
  const kpiPromotores = document.getElementById("kpi-promotores");
  const kpiDetratores = document.getElementById("kpi-detratores");
  const kpiNotaMedia = document.getElementById("kpi-nota-media");
  const kpiTotalAvaliacoes = document.getElementById("kpi-total-avaliacoes");
  const kpiPendentes = document.getElementById("kpi-pendentes");
  const kpiResolvidas = document.getElementById("kpi-resolvidas");
  const kpiAlertaPendente = document.getElementById("kpi-alerta-pendente");
  const distribuicaoLista = document.getElementById("distribuicao-lista");
  const graficoEvolucao = document.getElementById("grafico-evolucao");
  const listaDesempenhoProf = document.getElementById("lista-desempenho-profissionais");
  const listaDesempenhoCamp = document.getElementById("lista-desempenho-campanhas");

  // Ouvidoria
  const tbodyNegativas = document.getElementById("tabela-negativas-body");
  const botoesFiltro = document.querySelectorAll(".filtro-btn");
  const btnAtualizar = document.getElementById("btn-atualizar");
  const inputBusca = document.getElementById("filtro-busca");
  const selectFiltroProf = document.getElementById("filtro-profissional");

  // WhatsApp
  const waCampanha = document.getElementById("wa-campanha");
  const waNome = document.getElementById("wa-nome");
  const waTelefone = document.getElementById("wa-telefone");
  const waMensagem = document.getElementById("wa-mensagem");
  const btnAbrirWhatsapp = document.getElementById("btn-abrir-whatsapp");
  const btnCopiarLink = document.getElementById("btn-copiar-link");
  const waFeedback = document.getElementById("wa-feedback");
  const waUrlPublica = document.getElementById("wa-url-publica");

  // Profissionais CRUD
  const formProfissional = document.getElementById("form-profissional");
  const profFormTitulo = document.getElementById("prof-form-titulo");
  const profIdEdicao = document.getElementById("prof-id-edicao");
  const profNome = document.getElementById("prof-nome");
  const profCargo = document.getElementById("prof-cargo");
  const profAtivo = document.getElementById("prof-ativo");
  const btnCriarProfissional = document.getElementById("btn-criar-profissional");
  const btnCancelarProf = document.getElementById("btn-cancelar-prof");
  const contadorProfissionais = document.getElementById("contador-profissionais");
  const tbodyProfissionais = document.getElementById("tabela-profissionais-body");

  // Campanhas & QR Code
  const formCampanha = document.getElementById("form-campanha");
  const campTitulo = document.getElementById("camp-titulo");
  const campCanal = document.getElementById("camp-canal");
  const campSlug = document.getElementById("camp-slug");
  const campAtiva = document.getElementById("camp-ativa");
  const btnCriarCampanha = document.getElementById("btn-criar-campanha");
  const contadorCampanhas = document.getElementById("contador-campanhas");
  const listaCampanhas = document.getElementById("lista-campanhas");

  // Modal QR Code
  const modalQrCode = document.getElementById("modal-qrcode");
  const qrModalTitulo = document.getElementById("qr-modal-titulo");
  const qrModalSubtitulo = document.getElementById("qr-modal-subtitulo");
  const qrSvgContainer = document.getElementById("qr-svg-container");
  const qrModalUrl = document.getElementById("qr-modal-url");
  const btnQrFechar = document.getElementById("btn-qr-fechar");
  const btnQrBaixarPng = document.getElementById("btn-qr-baixar-png");
  const btnQrBaixarSvg = document.getElementById("btn-qr-baixar-svg");
  const btnQrImprimir = document.getElementById("btn-qr-imprimir");

  // Configurações & Equipe
  const avisoPermissaoConfig = document.getElementById("aviso-permissao-config");
  const formEmpresa = document.getElementById("form-empresa");
  const cfgNomeFantasia = document.getElementById("cfg-nome-fantasia");
  const cfgCnpj = document.getElementById("cfg-cnpj");
  const cfgCep = document.getElementById("cfg-cep");
  const btnCfgCep = document.getElementById("btn-cfg-cep");
  const cfgGoogleLink = document.getElementById("cfg-google-link");
  const cfgLogradouro = document.getElementById("cfg-logradouro");
  const cfgCidade = document.getElementById("cfg-cidade");
  const cfgUf = document.getElementById("cfg-uf");
  const btnSalvarEmpresa = document.getElementById("btn-salvar-empresa");

  const formUsuario = document.getElementById("form-usuario");
  const usrNome = document.getElementById("usr-nome");
  const usrPerfil = document.getElementById("usr-perfil");
  const usrEmail = document.getElementById("usr-email");
  const usrSenha = document.getElementById("usr-senha");
  const btnCriarUsuario = document.getElementById("btn-criar-usuario");
  const tbodyUsuarios = document.getElementById("tabela-usuarios-body");

  // Preenche cabeçalho da sessão
  headerEmpresa.textContent = usuario.nome_fantasia_empresa || "Painel de Reputação";
  headerUsuario.textContent = `${usuario.nome} (${usuario.perfil})`;
  linkTelaAvaliacao.href = `avaliar.html?empresa=${usuario.id_empresa}`;

  function exibirErro(mensagem) {
    alertaDashboard.textContent = mensagem;
    alertaDashboard.classList.remove("oculto");
  }

  function limparErro() {
    alertaDashboard.textContent = "";
    alertaDashboard.classList.add("oculto");
  }

  function formatarNumeroBR(valor, casas = 1) {
    return Number(valor || 0).toLocaleString("pt-BR", {
      minimumFractionDigits: casas,
      maximumFractionDigits: casas,
    });
  }

  function formatarTelefoneInput(valor) {
    const digitos = valor.replace(/\D/g, "").slice(0, 11);
    if (digitos.length <= 2) return digitos;
    if (digitos.length <= 6) return `(${digitos.slice(0, 2)}) ${digitos.slice(2)}`;
    if (digitos.length <= 10) {
      return `(${digitos.slice(0, 2)}) ${digitos.slice(2, 6)}-${digitos.slice(6)}`;
    }
    return `(${digitos.slice(0, 2)}) ${digitos.slice(2, 7)}-${digitos.slice(7)}`;
  }

  function formatarDataHora(isoString) {
    if (!isoString) return "--";
    const data = new Date(isoString);
    if (Number.isNaN(data.getTime())) return isoString;
    return data.toLocaleString("pt-BR", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
    });
  }

  function construirUrlCampanha(codigoSlug) {
    const slug = (codigoSlug || "").trim();
    const caminho = slug
      ? `avaliar.html?empresa=${usuario.id_empresa}&campanha=${encodeURIComponent(slug)}`
      : `avaliar.html?empresa=${usuario.id_empresa}`;
    return new URL(caminho, window.location.href).href;
  }

  // --------------------------------------------------------------------------
  // Alternância de Abas Internas
  // --------------------------------------------------------------------------
  dashTabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      const alvo = tab.dataset.tab;
      dashTabs.forEach((b) => {
        const ativo = b.dataset.tab === alvo;
        b.classList.toggle("ativo", ativo);
        b.setAttribute("aria-selected", String(ativo));
      });
      Object.entries(paineis).forEach(([chave, painel]) => {
        if (painel) painel.classList.toggle("oculto", chave !== alvo);
      });
    });
  });

  // --------------------------------------------------------------------------
  // Renderização: Distribuição, Evolução 7 dias (SVG), Profissionais e Canais
  // --------------------------------------------------------------------------
  function renderizarDistribuicao(distribuicao, total) {
    distribuicaoLista.innerHTML = "";
    const notas = [5, 4, 3, 2, 1];

    notas.forEach((nota) => {
      const qtd = Number(distribuicao[`nota_${nota}`] || 0);
      const percentual = total > 0 ? Math.round((qtd / total) * 100) : 0;

      const linha = document.createElement("div");
      linha.className = "dist-linha";

      const rotulo = document.createElement("span");
      rotulo.textContent = `${nota} ★`;

      const trilha = document.createElement("div");
      trilha.className = "dist-trilha";

      const barra = document.createElement("div");
      barra.className = `dist-barra ${nota >= 4 ? "positiva" : "negativa"}`;
      barra.style.width = `${percentual}%`;
      trilha.appendChild(barra);

      const valor = document.createElement("span");
      valor.className = "dist-qtd tabular";
      valor.textContent = String(qtd);

      linha.appendChild(rotulo);
      linha.appendChild(trilha);
      linha.appendChild(valor);
      distribuicaoLista.appendChild(linha);
    });
  }

  function renderizarGraficoEvolucao(evolucao) {
    graficoEvolucao.innerHTML = "";
    const serie = Array.isArray(evolucao) ? evolucao : [];

    if (serie.length === 0) {
      const vazio = document.createElement("div");
      vazio.className = "vazio-suave";
      vazio.style.width = "100%";
      vazio.textContent = "Sem registros nos últimos 7 dias.";
      graficoEvolucao.appendChild(vazio);
      return;
    }

    const maxTotal = Math.max(1, ...serie.map((d) => Number(d.total || 0)));
    const svgNS = "http://www.w3.org/2000/svg";
    const largura = 490;
    const altura = 180;
    const padX = 24;
    const padTop = 18;
    const baseY = 148;
    const areaAltura = baseY - padTop;
    const passo = (largura - padX * 2) / serie.length;
    const larguraBarra = Math.min(34, passo * 0.56);

    const svg = document.createElementNS(svgNS, "svg");
    svg.setAttribute("viewBox", `0 0 ${largura} ${altura}`);
    svg.setAttribute("class", "grafico-svg");
    svg.setAttribute("role", "img");
    svg.setAttribute("aria-label", "Gráfico de evolução dos últimos 7 dias");

    // Linhas de grade horizontais
    [0, 0.5, 1].forEach((fracao) => {
      const y = baseY - areaAltura * fracao;
      const linha = document.createElementNS(svgNS, "line");
      linha.setAttribute("x1", String(padX));
      linha.setAttribute("x2", String(largura - padX));
      linha.setAttribute("y1", String(y));
      linha.setAttribute("y2", String(y));
      linha.setAttribute("stroke", fracao === 0 ? "#CBD5E1" : "#E2E8F0");
      linha.setAttribute("stroke-dasharray", fracao === 0 ? "" : "3 3");
      svg.appendChild(linha);
    });

    serie.forEach((dia, idx) => {
      const prom = Number(dia.promotores || 0);
      const det = Number(dia.detratores || 0);
      const total = Number(dia.total || prom + det);
      const cx = padX + passo * idx + passo / 2;
      const x = cx - larguraBarra / 2;

      const altProm = (prom / maxTotal) * areaAltura;
      const altDet = (det / maxTotal) * areaAltura;

      // Barra base (detratores embaixo ou promotores embaixo)
      if (prom > 0) {
        const rectProm = document.createElementNS(svgNS, "rect");
        rectProm.setAttribute("x", String(x));
        rectProm.setAttribute("y", String(baseY - altProm));
        rectProm.setAttribute("width", String(larguraBarra));
        rectProm.setAttribute("height", String(Math.max(3, altProm)));
        rectProm.setAttribute("rx", "4");
        rectProm.setAttribute("fill", "#10B981");
        const title = document.createElementNS(svgNS, "title");
        title.textContent = `${dia.label}: ${prom} promotor(es), ${det} detrator(es)`;
        rectProm.appendChild(title);
        svg.appendChild(rectProm);
      }

      if (det > 0) {
        const yDet = baseY - altProm - altDet;
        const rectDet = document.createElementNS(svgNS, "rect");
        rectDet.setAttribute("x", String(x));
        rectDet.setAttribute("y", String(Math.max(padTop, yDet)));
        rectDet.setAttribute("width", String(larguraBarra));
        rectDet.setAttribute("height", String(Math.max(3, altDet)));
        rectDet.setAttribute("rx", "4");
        rectDet.setAttribute("fill", "#F59E0B");
        const title = document.createElementNS(svgNS, "title");
        title.textContent = `${dia.label}: ${prom} promotor(es), ${det} detrator(es)`;
        rectDet.appendChild(title);
        svg.appendChild(rectDet);
      }

      if (total > 0) {
        const txtTotal = document.createElementNS(svgNS, "text");
        txtTotal.setAttribute("x", String(cx));
        txtTotal.setAttribute("y", String(Math.max(12, baseY - altProm - altDet - 5)));
        txtTotal.setAttribute("text-anchor", "middle");
        txtTotal.setAttribute("font-size", "10.5");
        txtTotal.setAttribute("font-weight", "700");
        txtTotal.setAttribute("fill", "#334155");
        txtTotal.textContent = String(total);
        svg.appendChild(txtTotal);
      }

      const txtLabel = document.createElementNS(svgNS, "text");
      txtLabel.setAttribute("x", String(cx));
      txtLabel.setAttribute("y", "168");
      txtLabel.setAttribute("text-anchor", "middle");
      txtLabel.setAttribute("font-size", "11");
      txtLabel.setAttribute("fill", "#64748B");
      txtLabel.textContent = dia.label || dia.data || "";
      svg.appendChild(txtLabel);
    });

    graficoEvolucao.appendChild(svg);
  }

  function renderizarRankingProfissionais(lista) {
    listaDesempenhoProf.innerHTML = "";
    const itens = Array.isArray(lista) ? lista : [];
    if (itens.length === 0) {
      const vazio = document.createElement("div");
      vazio.className = "vazio-suave";
      vazio.textContent = "Nenhuma avaliação vinculada a profissionais ainda.";
      listaDesempenhoProf.appendChild(vazio);
      return;
    }

    itens.forEach((p) => {
      const card = document.createElement("div");
      card.className = "ranking-item";

      const topo = document.createElement("div");
      topo.className = "ranking-topo";

      const info = document.createElement("div");
      const nome = document.createElement("div");
      nome.className = "ranking-nome";
      nome.textContent = p.nome;
      info.appendChild(nome);

      if (p.cargo_especialidade) {
        const cargo = document.createElement("div");
        cargo.className = "ranking-sub";
        cargo.textContent = p.cargo_especialidade;
        info.appendChild(cargo);
      }

      const notaBadge = document.createElement("span");
      notaBadge.className = "badge badge-info tabular";
      notaBadge.textContent = `${formatarNumeroBR(p.nota_media, 2)} ★ (${p.total})`;

      topo.appendChild(info);
      topo.appendChild(notaBadge);

      const trilha = document.createElement("div");
      trilha.className = "ranking-barra-trilha";
      const barra = document.createElement("div");
      barra.className = "ranking-barra-valor";
      barra.style.width = `${Math.min(100, Math.round((Number(p.nota_media || 0) / 5) * 100))}%`;
      trilha.appendChild(barra);

      const rodape = document.createElement("div");
      rodape.className = "ranking-sub tabular";
      rodape.textContent = `${p.promotores || 0} promotor(es) • ${p.detratores || 0} detrator(es)`;

      card.appendChild(topo);
      card.appendChild(trilha);
      card.appendChild(rodape);
      listaDesempenhoProf.appendChild(card);
    });
  }

  function renderizarRankingCampanhas(lista) {
    listaDesempenhoCamp.innerHTML = "";
    const itens = Array.isArray(lista) ? lista : [];
    if (itens.length === 0) {
      const vazio = document.createElement("div");
      vazio.className = "vazio-suave";
      vazio.textContent = "Nenhuma avaliação atribuída a campanhas ainda.";
      listaDesempenhoCamp.appendChild(vazio);
      return;
    }

    const maxVol = Math.max(1, ...itens.map((c) => Number(c.total || 0)));

    itens.forEach((c) => {
      const card = document.createElement("div");
      card.className = "ranking-item";

      const topo = document.createElement("div");
      topo.className = "ranking-topo";

      const info = document.createElement("div");
      const titulo = document.createElement("div");
      titulo.className = "ranking-nome";
      titulo.textContent = c.titulo;
      const canal = document.createElement("div");
      canal.className = "ranking-sub";
      canal.textContent = c.canal || "CANAL";
      info.appendChild(titulo);
      info.appendChild(canal);

      const badge = document.createElement("span");
      badge.className = "badge badge-neutro tabular";
      badge.textContent = `${c.total} aval. • ${formatarNumeroBR(c.nota_media, 1)} ★`;

      topo.appendChild(info);
      topo.appendChild(badge);

      const trilha = document.createElement("div");
      trilha.className = "ranking-barra-trilha";
      const barra = document.createElement("div");
      barra.className = "ranking-barra-valor";
      barra.style.width = `${Math.round((Number(c.total || 0) / maxVol) * 100)}%`;
      trilha.appendChild(barra);

      card.appendChild(topo);
      card.appendChild(trilha);
      listaDesempenhoCamp.appendChild(card);
    });
  }

  // --------------------------------------------------------------------------
  // Carregamento de Métricas e Ouvidoria
  // --------------------------------------------------------------------------
  async function carregarMetricas() {
    const metricas = await apiRequest(`/empresas/${usuario.id_empresa}/metricas`, {
      auth: true,
    });

    const zona = classificarZonaNps(metricas.nps, metricas.total_avaliacoes);
    kpiNpsValor.textContent =
      metricas.total_avaliacoes > 0 ? formatarNumeroBR(metricas.nps, 1) : "--";
    kpiNpsZona.textContent = zona.texto;
    kpiNpsZona.className = `badge ${zona.classe}`;

    kpiPromotores.textContent = `${formatarNumeroBR(metricas.percentual_promotores, 1)}%`;
    kpiDetratores.textContent = `${formatarNumeroBR(metricas.percentual_detratores, 1)}%`;

    kpiNotaMedia.textContent = formatarNumeroBR(metricas.nota_media, 2);
    kpiTotalAvaliacoes.textContent = String(metricas.total_avaliacoes);

    kpiPendentes.textContent = String(metricas.pendentes_tratativa);
    kpiResolvidas.textContent = String(metricas.resolvidas_tratativa);

    if (metricas.pendentes_tratativa > 0) {
      kpiAlertaPendente.textContent = `${metricas.pendentes_tratativa} pendente(s)`;
      kpiAlertaPendente.className = "badge badge-pendente";
    } else {
      kpiAlertaPendente.textContent = "Em dia";
      kpiAlertaPendente.className = "badge badge-resolvido";
    }

    renderizarDistribuicao(metricas.distribuicao_notas || {}, metricas.total_avaliacoes);
    renderizarGraficoEvolucao(metricas.evolucao_diaria || []);
    renderizarRankingProfissionais(metricas.por_profissional || []);
    renderizarRankingCampanhas(metricas.por_campanha || []);
  }

  async function marcarComoResolvido(idAvaliacao, botao) {
    limparErro();
    botao.disabled = true;
    botao.textContent = "Salvando...";

    try {
      await apiRequest(`/avaliacoes/${idAvaliacao}/resolver`, {
        method: "PATCH",
        auth: true,
      });
      mostrarToast("Manifestação marcada como resolvida.", "sucesso");
      await Promise.all([carregarMetricas(), carregarNegativas()]);
    } catch (erro) {
      exibirErro(erro.message);
      mostrarToast(erro.message, "erro");
      botao.disabled = false;
      botao.textContent = "Marcar como Resolvido";
    }
  }

  function criarCelulaTexto(principal, secundario = null) {
    const td = document.createElement("td");
    const spanPrincipal = document.createElement("span");
    spanPrincipal.textContent = principal;
    td.appendChild(spanPrincipal);

    if (secundario) {
      const spanSec = document.createElement("span");
      spanSec.className = "celula-sub";
      spanSec.textContent = secundario;
      td.appendChild(spanSec);
    }
    return td;
  }

  async function carregarNegativas() {
    tbodyNegativas.innerHTML = `
      <tr>
        <td colspan="7" class="tabela-vazia">Carregando avaliações negativas...</td>
      </tr>
    `;

    const query = new URLSearchParams({ status: statusFiltroAtual });
    if (buscaAtual.trim()) {
      query.set("busca", buscaAtual.trim());
    }
    if (profissionalFiltroAtual) {
      query.set("id_profissional", profissionalFiltroAtual);
    }

    const itens = await apiRequest(`/avaliacoes/negativas?${query.toString()}`, {
      auth: true,
    });

    tbodyNegativas.innerHTML = "";

    if (!itens || itens.length === 0) {
      const tr = document.createElement("tr");
      const td = document.createElement("td");
      td.colSpan = 7;
      td.className = "tabela-vazia";
      td.textContent =
        statusFiltroAtual === "PENDENTE" && !buscaAtual && !profissionalFiltroAtual
          ? "Nenhum feedback negativo pendente de tratativa."
          : "Nenhum registro encontrado para os filtros aplicados.";
      tr.appendChild(td);
      tbodyNegativas.appendChild(tr);
      return;
    }

    itens.forEach((item) => {
      const tr = document.createElement("tr");

      // 1. Data
      const tdData = document.createElement("td");
      tdData.className = "tabular";
      tdData.textContent = formatarDataHora(item.data_avaliacao);
      tr.appendChild(tdData);

      // 2. Nota
      const tdNota = document.createElement("td");
      const pilula = document.createElement("span");
      pilula.className = "nota-pilula tabular";
      pilula.textContent = `${item.nota} ★`;
      tdNota.appendChild(pilula);
      tr.appendChild(tdNota);

      // 3. Cliente / Contato
      const tdCliente = document.createElement("td");
      const nomeSpan = document.createElement("span");
      nomeSpan.className = "celula-cliente-nome";
      nomeSpan.textContent = item.nome_cliente || "Cliente não identificado";
      tdCliente.appendChild(nomeSpan);

      if (item.telefone_cliente) {
        const digitos = item.telefone_cliente.replace(/\D/g, "");
        if (digitos.length >= 10) {
          const numeroComDdi = digitos.startsWith("55") ? digitos : `55${digitos}`;
          const linkTel = document.createElement("a");
          linkTel.className = "celula-sub tabular";
          linkTel.href = `https://wa.me/${numeroComDdi}`;
          linkTel.target = "_blank";
          linkTel.rel = "noopener";
          linkTel.textContent = `${item.telefone_cliente} (WhatsApp)`;
          tdCliente.appendChild(linkTel);
        } else {
          const telSpan = document.createElement("span");
          telSpan.className = "celula-sub tabular";
          telSpan.textContent = item.telefone_cliente;
          tdCliente.appendChild(telSpan);
        }
      } else {
        const semTel = document.createElement("span");
        semTel.className = "celula-sub";
        semTel.textContent = "Sem telefone informado";
        tdCliente.appendChild(semTel);
      }
      tr.appendChild(tdCliente);

      // 4. Relato Interno
      const tdRelato = document.createElement("td");
      tdRelato.className = "celula-relato";
      tdRelato.textContent = item.comentario_interno || "Sem comentário escrito pelo cliente.";
      tr.appendChild(tdRelato);

      // 5. Origem
      const profTexto = item.profissional_nome || "Atendimento geral";
      const campTexto = item.campanha_titulo
        ? `${item.campanha_titulo}${item.campanha_canal ? ` (${item.campanha_canal})` : ""}`
        : "Canal direto";
      tr.appendChild(criarCelulaTexto(profTexto, campTexto));

      // 6. Status
      const tdStatus = document.createElement("td");
      const badgeStatus = document.createElement("span");
      if (item.status_tratativa === "RESOLVIDO") {
        badgeStatus.className = "badge badge-resolvido";
        badgeStatus.textContent = "Resolvido";
      } else {
        badgeStatus.className = "badge badge-pendente";
        badgeStatus.textContent = "Pendente";
      }
      tdStatus.appendChild(badgeStatus);
      if (item.resolvido_em) {
        const subData = document.createElement("span");
        subData.className = "celula-sub tabular";
        subData.textContent = formatarDataHora(item.resolvido_em);
        tdStatus.appendChild(subData);
      }
      tr.appendChild(tdStatus);

      // 7. Ação
      const tdAcao = document.createElement("td");
      if (item.status_tratativa === "PENDENTE") {
        const btnResolver = document.createElement("button");
        btnResolver.type = "button";
        btnResolver.className = "btn btn-primary btn-sm";
        btnResolver.textContent = "Marcar como Resolvido";
        btnResolver.addEventListener("click", () =>
          marcarComoResolvido(item.id_avaliacao, btnResolver)
        );
        tdAcao.appendChild(btnResolver);
      } else {
        const concluido = document.createElement("span");
        concluido.className = "celula-sub";
        concluido.textContent = "Tratado";
        tdAcao.appendChild(concluido);
      }
      tr.appendChild(tdAcao);

      tbodyNegativas.appendChild(tr);
    });
  }

  // --------------------------------------------------------------------------
  // Gerador de Link Pós-Atendimento (WhatsApp)
  // --------------------------------------------------------------------------
  function atualizarPreviewWhatsapp() {
    const slugSelecionado = waCampanha.value || "whatsapp-pos-consulta";
    const urlAvaliacao = construirUrlCampanha(slugSelecionado);
    waUrlPublica.textContent = urlAvaliacao;

    const nome = waNome.value.trim();
    const saudacao = nome ? `Olá, ${nome}!` : "Olá!";
    const textoBase = waMensagem.value.trim();
    const mensagemCompleta = `${saudacao} ${textoBase}\n\nAvalie em menos de 30 segundos:\n${urlAvaliacao}`;

    const digitos = waTelefone.value.replace(/\D/g, "");
    const numeroDestino =
      digitos.length >= 10
        ? digitos.startsWith("55")
          ? digitos
          : `55${digitos}`
        : "";

    const caminhoWa = numeroDestino
      ? `https://wa.me/${numeroDestino}?text=${encodeURIComponent(mensagemCompleta)}`
      : `https://wa.me/?text=${encodeURIComponent(mensagemCompleta)}`;

    btnAbrirWhatsapp.href = caminhoWa;
  }

  waMensagem.value = `Agradecemos pela sua visita à ${usuario.nome_fantasia_empresa}. Como foi o seu atendimento hoje?`;
  atualizarPreviewWhatsapp();

  waCampanha.addEventListener("change", atualizarPreviewWhatsapp);
  waNome.addEventListener("input", atualizarPreviewWhatsapp);
  waTelefone.addEventListener("input", () => {
    waTelefone.value = formatarTelefoneInput(waTelefone.value);
    atualizarPreviewWhatsapp();
  });
  waMensagem.addEventListener("input", atualizarPreviewWhatsapp);

  btnCopiarLink.addEventListener("click", async () => {
    const url = construirUrlCampanha(waCampanha.value || "whatsapp-pos-consulta");
    try {
      await navigator.clipboard.writeText(url);
      waFeedback.textContent = "Link de avaliação copiado para a área de transferência.";
      waFeedback.classList.remove("oculto");
      mostrarToast("Link copiado!", "sucesso");
      setTimeout(() => waFeedback.classList.add("oculto"), 3000);
    } catch {
      waFeedback.textContent = `Copie manualmente o link: ${url}`;
      waFeedback.classList.remove("oculto");
    }
  });

  // --------------------------------------------------------------------------
  // CRUD de Profissionais
  // --------------------------------------------------------------------------
  function popularSelectProfissionais() {
    const valorAnterior = selectFiltroProf.value;
    selectFiltroProf.innerHTML = '<option value="">Todos os profissionais</option>';
    profissionaisCache.forEach((p) => {
      const opt = document.createElement("option");
      opt.value = String(p.id_profissional);
      opt.textContent = p.cargo_especialidade ? `${p.nome} (${p.cargo_especialidade})` : p.nome;
      selectFiltroProf.appendChild(opt);
    });
    selectFiltroProf.value = valorAnterior;
  }

  function resetarFormularioProfissional() {
    profIdEdicao.value = "";
    profFormTitulo.textContent = "Cadastrar Profissional";
    btnCriarProfissional.textContent = "Salvar Profissional";
    btnCancelarProf.classList.add("oculto");
    formProfissional.reset();
    profAtivo.checked = true;
  }

  function iniciarEdicaoProfissional(prof) {
    profIdEdicao.value = String(prof.id_profissional);
    profNome.value = prof.nome || "";
    profCargo.value = prof.cargo_especialidade || "";
    profAtivo.checked = Boolean(prof.ativo);
    profFormTitulo.textContent = `Editar: ${prof.nome}`;
    btnCriarProfissional.textContent = "Atualizar Profissional";
    btnCancelarProf.classList.remove("oculto");
    profNome.focus();
  }

  btnCancelarProf.addEventListener("click", resetarFormularioProfissional);

  async function carregarProfissionais() {
    const lista = await apiRequest("/profissional/profissionais", { auth: true });
    profissionaisCache = Array.isArray(lista) ? lista : [];
    contadorProfissionais.textContent = `${profissionaisCache.length} cadastrado(s)`;
    popularSelectProfissionais();

    tbodyProfissionais.innerHTML = "";
    if (profissionaisCache.length === 0) {
      tbodyProfissionais.innerHTML = `
        <tr>
          <td colspan="4" class="tabela-vazia">Nenhum profissional cadastrado ainda.</td>
        </tr>
      `;
      return;
    }

    profissionaisCache.forEach((p) => {
      const tr = document.createElement("tr");

      const tdNome = document.createElement("td");
      tdNome.innerHTML = "";
      const strong = document.createElement("strong");
      strong.textContent = p.nome;
      tdNome.appendChild(strong);

      const tdCargo = document.createElement("td");
      tdCargo.textContent = p.cargo_especialidade || "Atendimento geral";

      const tdStatus = document.createElement("td");
      const badge = document.createElement("span");
      badge.className = p.ativo ? "badge badge-resolvido" : "badge badge-neutro";
      badge.textContent = p.ativo ? "Ativo" : "Inativo";
      tdStatus.appendChild(badge);

      const tdAcoes = document.createElement("td");
      const grupo = document.createElement("div");
      grupo.className = "tabela-acoes";

      const btnEditar = document.createElement("button");
      btnEditar.type = "button";
      btnEditar.className = "btn btn-secondary btn-sm";
      btnEditar.textContent = "Editar";
      btnEditar.addEventListener("click", () => iniciarEdicaoProfissional(p));

      const btnToggle = document.createElement("button");
      btnToggle.type = "button";
      btnToggle.className = "btn btn-secondary btn-sm";
      btnToggle.textContent = p.ativo ? "Desativar" : "Ativar";
      btnToggle.addEventListener("click", async () => {
        try {
          await apiRequest(`/profissional/${p.id_profissional}`, {
            method: "PATCH",
            body: { ativo: !p.ativo },
            auth: true,
          });
          mostrarToast(
            `${p.nome} ${!p.ativo ? "ativado(a)" : "desativado(a)"} com sucesso.`,
            "sucesso"
          );
          await carregarProfissionais();
        } catch (erro) {
          mostrarToast(erro.message, "erro");
        }
      });

      const btnExcluir = document.createElement("button");
      btnExcluir.type = "button";
      btnExcluir.className = "btn btn-danger-ghost btn-sm";
      btnExcluir.textContent = "Excluir";
      btnExcluir.addEventListener("click", async () => {
        if (!window.confirm(`Excluir o profissional "${p.nome}"?`)) return;
        try {
          await apiRequest(`/profissional/delete/${p.id_profissional}`, {
            method: "DELETE",
            auth: true,
          });
          mostrarToast("Profissional removido.", "sucesso");
          if (profIdEdicao.value === String(p.id_profissional)) {
            resetarFormularioProfissional();
          }
          await Promise.all([carregarProfissionais(), carregarMetricas()]);
        } catch (erro) {
          mostrarToast(erro.message, "erro");
        }
      });

      grupo.appendChild(btnEditar);
      grupo.appendChild(btnToggle);
      grupo.appendChild(btnExcluir);
      tdAcoes.appendChild(grupo);

      tr.appendChild(tdNome);
      tr.appendChild(tdCargo);
      tr.appendChild(tdStatus);
      tr.appendChild(tdAcoes);
      tbodyProfissionais.appendChild(tr);
    });
  }

  formProfissional.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    const nome = profNome.value.trim();
    const cargo = profCargo.value.trim();
    const ativo = profAtivo.checked;

    if (!nome) {
      mostrarToast("Informe o nome do profissional.", "aviso");
      profNome.focus();
      return;
    }

    btnCriarProfissional.disabled = true;
    try {
      const idEdicao = profIdEdicao.value;
      if (idEdicao) {
        await apiRequest(`/profissional/${idEdicao}`, {
          method: "PATCH",
          body: { nome, cargo_especialidade: cargo || null, ativo },
          auth: true,
        });
        mostrarToast("Profissional atualizado!", "sucesso");
      } else {
        await apiRequest("/profissional/", {
          method: "POST",
          body: { nome, cargo_especialidade: cargo || null, ativo },
          auth: true,
        });
        mostrarToast("Profissional cadastrado com sucesso!", "sucesso");
      }
      resetarFormularioProfissional();
      await Promise.all([carregarProfissionais(), carregarMetricas()]);
    } catch (erro) {
      mostrarToast(erro.message, "erro");
    } finally {
      btnCriarProfissional.disabled = false;
    }
  });

  // --------------------------------------------------------------------------
  // CRUD de Campanhas & Modal QR Code Offline
  // --------------------------------------------------------------------------
  function abrirModalQrCode(campanha) {
    const url = construirUrlCampanha(campanha.codigo_slug);
    const svg = gerarQrCodeSvg(url, { tamanho: 240, margem: 3 });

    qrModalAtual = {
      url,
      titulo: campanha.titulo,
      slug: campanha.codigo_slug,
      svg,
    };

    qrModalTitulo.textContent = campanha.titulo;
    qrModalSubtitulo.textContent = `Canal: ${campanha.canal} • Slug: ${campanha.codigo_slug}`;
    qrModalUrl.textContent = url;
    qrSvgContainer.innerHTML = svg;
    modalQrCode.classList.remove("oculto");
  }

  function fecharModalQrCode() {
    modalQrCode.classList.add("oculto");
  }

  btnQrFechar.addEventListener("click", fecharModalQrCode);
  modalQrCode.addEventListener("click", (e) => {
    if (e.target === modalQrCode) fecharModalQrCode();
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && !modalQrCode.classList.contains("oculto")) {
      fecharModalQrCode();
    }
  });

  btnQrBaixarSvg.addEventListener("click", () => {
    if (!qrModalAtual.svg) return;
    const blob = new Blob([qrModalAtual.svg], { type: "image/svg+xml;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `qrcode-${qrModalAtual.slug || "campanha"}.svg`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
    mostrarToast("QR Code SVG baixado.", "sucesso");
  });

  btnQrBaixarPng.addEventListener("click", () => {
    if (!qrModalAtual.svg) return;
    const img = new Image();
    const svgBlob = new Blob([qrModalAtual.svg], { type: "image/svg+xml;charset=utf-8" });
    const svgUrl = URL.createObjectURL(svgBlob);
    img.onload = () => {
      const canvas = document.createElement("canvas");
      canvas.width = 480;
      canvas.height = 480;
      const ctx = canvas.getContext("2d");
      ctx.fillStyle = "#FFFFFF";
      ctx.fillRect(0, 0, canvas.width, canvas.height);
      ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
      URL.revokeObjectURL(svgUrl);

      canvas.toBlob((pngBlob) => {
        if (!pngBlob) return;
        const pngUrl = URL.createObjectURL(pngBlob);
        const a = document.createElement("a");
        a.href = pngUrl;
        a.download = `qrcode-${qrModalAtual.slug || "campanha"}.png`;
        document.body.appendChild(a);
        a.click();
        a.remove();
        URL.revokeObjectURL(pngUrl);
        mostrarToast("QR Code PNG baixado.", "sucesso");
      }, "image/png");
    };
    img.src = svgUrl;
  });

  btnQrImprimir.addEventListener("click", () => {
    if (!qrModalAtual.svg) return;
    const janela = window.open("", "_blank", "width=520,height=680");
    if (!janela) {
      mostrarToast("Permita pop-ups para abrir a visualização de impressão.", "aviso");
      return;
    }
    const empresaTexto = headerEmpresa.textContent || "Avalie nosso atendimento";
    janela.document.write(`
      <!DOCTYPE html>
      <html lang="pt-BR">
      <head>
        <meta charset="UTF-8" />
        <title>Imprimir QR Code - ${qrModalAtual.titulo}</title>
        <style>
          body { font-family: "Segoe UI", system-ui, sans-serif; margin: 0; padding: 36px; text-align: center; color: #0F172A; }
          .poster { border: 2px solid #E2E8F0; border-radius: 16px; padding: 32px 24px; max-width: 380px; margin: 0 auto; }
          h1 { font-size: 20px; margin: 0 0 6px; }
          p { font-size: 14px; color: #475569; margin: 0 0 20px; }
          .qr { margin: 16px auto; display: flex; justify-content: center; }
          .rodape { font-size: 12px; color: #64748B; margin-top: 16px; word-break: break-all; }
        </style>
      </head>
      <body>
        <div class="poster">
          <h1>${empresaTexto}</h1>
          <p>Aponte a câmera do celular para avaliar seu atendimento em menos de 30 segundos.</p>
          <div class="qr">${qrModalAtual.svg}</div>
          <strong>${qrModalAtual.titulo}</strong>
          <div class="rodape">${qrModalAtual.url}</div>
        </div>
        <script>window.onload = function() { window.print(); };<\/script>
      </body>
      </html>
    `);
    janela.document.close();
  });

  function popularSelectCampanhasWhatsapp() {
    const selecionada = waCampanha.value;
    waCampanha.innerHTML = "";

    if (campanhasCache.length === 0) {
      const opt = document.createElement("option");
      opt.value = "whatsapp-pos-consulta";
      opt.textContent = "Padrão (whatsapp-pos-consulta)";
      waCampanha.appendChild(opt);
      atualizarPreviewWhatsapp();
      return;
    }

    campanhasCache.forEach((c) => {
      const opt = document.createElement("option");
      opt.value = c.codigo_slug;
      opt.textContent = `${c.titulo} (${c.canal})${c.ativa ? "" : " [Inativa]"}`;
      waCampanha.appendChild(opt);
    });

    if (selecionada && campanhasCache.some((c) => c.codigo_slug === selecionada)) {
      waCampanha.value = selecionada;
    } else {
      const padraoWa = campanhasCache.find((c) => c.canal === "WHATSAPP" && c.ativa);
      if (padraoWa) waCampanha.value = padraoWa.codigo_slug;
    }
    atualizarPreviewWhatsapp();
  }

  async function carregarCampanhas() {
    const lista = await apiRequest("/campanha/campanhas", { auth: true });
    campanhasCache = Array.isArray(lista) ? lista : [];
    contadorCampanhas.textContent = `${campanhasCache.length} campanha(s)`;
    popularSelectCampanhasWhatsapp();

    listaCampanhas.innerHTML = "";
    if (campanhasCache.length === 0) {
      const vazio = document.createElement("div");
      vazio.className = "vazio-suave";
      vazio.textContent = "Nenhuma campanha cadastrada ainda.";
      listaCampanhas.appendChild(vazio);
      return;
    }

    campanhasCache.forEach((c) => {
      const card = document.createElement("article");
      card.className = "campanha-card";

      const topo = document.createElement("div");
      topo.className = "campanha-topo";

      const info = document.createElement("div");
      const titulo = document.createElement("h3");
      titulo.className = "campanha-titulo";
      titulo.textContent = c.titulo;

      const meta = document.createElement("div");
      meta.className = "campanha-meta";

      const badgeCanal = document.createElement("span");
      badgeCanal.className = "badge badge-info";
      badgeCanal.textContent = c.canal;

      const badgeAtiva = document.createElement("span");
      badgeAtiva.className = c.ativa ? "badge badge-resolvido" : "badge badge-neutro";
      badgeAtiva.textContent = c.ativa ? "Ativa" : "Inativa";

      const slugTag = document.createElement("span");
      slugTag.className = "campanha-slug";
      slugTag.textContent = c.codigo_slug;

      meta.appendChild(badgeCanal);
      meta.appendChild(badgeAtiva);
      meta.appendChild(slugTag);
      info.appendChild(titulo);
      info.appendChild(meta);
      topo.appendChild(info);

      const urlCamp = construirUrlCampanha(c.codigo_slug);

      const acoes = document.createElement("div");
      acoes.className = "campanha-acoes";

      const btnQr = document.createElement("button");
      btnQr.type = "button";
      btnQr.className = "btn btn-primary btn-sm";
      btnQr.textContent = "QR Code";
      btnQr.addEventListener("click", () => abrirModalQrCode(c));

      const btnCopiar = document.createElement("button");
      btnCopiar.type = "button";
      btnCopiar.className = "btn btn-secondary btn-sm";
      btnCopiar.textContent = "Copiar Link";
      btnCopiar.addEventListener("click", async () => {
        try {
          await navigator.clipboard.writeText(urlCamp);
          mostrarToast(`Link da campanha "${c.titulo}" copiado!`, "sucesso");
        } catch {
          mostrarToast(`URL: ${urlCamp}`, "info");
        }
      });

      const btnToggle = document.createElement("button");
      btnToggle.type = "button";
      btnToggle.className = "btn btn-secondary btn-sm";
      btnToggle.textContent = c.ativa ? "Desativar" : "Ativar";
      btnToggle.addEventListener("click", async () => {
        try {
          await apiRequest(`/campanha/${c.id_campanha}`, {
            method: "PATCH",
            body: { ativa: !c.ativa },
            auth: true,
          });
          mostrarToast(
            `Campanha "${c.titulo}" ${!c.ativa ? "ativada" : "desativada"}.`,
            "sucesso"
          );
          await carregarCampanhas();
        } catch (erro) {
          mostrarToast(erro.message, "erro");
        }
      });

      const btnExcluir = document.createElement("button");
      btnExcluir.type = "button";
      btnExcluir.className = "btn btn-danger-ghost btn-sm";
      btnExcluir.textContent = "Excluir";
      btnExcluir.addEventListener("click", async () => {
        if (!window.confirm(`Excluir a campanha "${c.titulo}"?`)) return;
        try {
          await apiRequest(`/campanha/delete/${c.id_campanha}`, {
            method: "DELETE",
            auth: true,
          });
          mostrarToast("Campanha removida.", "sucesso");
          await Promise.all([carregarCampanhas(), carregarMetricas()]);
        } catch (erro) {
          mostrarToast(erro.message, "erro");
        }
      });

      acoes.appendChild(btnQr);
      acoes.appendChild(btnCopiar);
      acoes.appendChild(btnToggle);
      acoes.appendChild(btnExcluir);

      card.appendChild(topo);
      card.appendChild(acoes);
      listaCampanhas.appendChild(card);
    });
  }

  formCampanha.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    const titulo = campTitulo.value.trim();
    const canal = campCanal.value;
    const codigoSlug = campSlug.value.trim();
    const ativa = campAtiva.checked;

    if (!titulo) {
      mostrarToast("Informe o título da campanha.", "aviso");
      campTitulo.focus();
      return;
    }

    btnCriarCampanha.disabled = true;
    try {
      const corpo = { titulo, canal, ativa };
      if (codigoSlug) corpo.codigo_slug = codigoSlug;

      await apiRequest("/campanha/", {
        method: "POST",
        body: corpo,
        auth: true,
      });
      formCampanha.reset();
      campAtiva.checked = true;
      mostrarToast("Campanha criada com sucesso!", "sucesso");
      await Promise.all([carregarCampanhas(), carregarMetricas()]);
    } catch (erro) {
      mostrarToast(erro.message, "erro");
    } finally {
      btnCriarCampanha.disabled = false;
    }
  });

  // --------------------------------------------------------------------------
  // Configurações da Empresa & Equipe (Usuários)
  // --------------------------------------------------------------------------
  const isAdmin = String(usuario.perfil || "").toUpperCase() === "ADMIN";
  if (!isAdmin) {
    avisoPermissaoConfig.classList.remove("oculto");
    [
      cfgNomeFantasia,
      cfgCep,
      btnCfgCep,
      cfgGoogleLink,
      cfgLogradouro,
      cfgCidade,
      cfgUf,
      btnSalvarEmpresa,
      usrNome,
      usrPerfil,
      usrEmail,
      usrSenha,
      btnCriarUsuario,
    ].forEach((el) => {
      if (el) el.disabled = true;
    });
  }

  function formatarCepInput(valor) {
    const d = valor.replace(/\D/g, "").slice(0, 8);
    if (d.length <= 5) return d;
    return `${d.slice(0, 5)}-${d.slice(5)}`;
  }

  cfgCep.addEventListener("input", () => {
    cfgCep.value = formatarCepInput(cfgCep.value);
  });

  cfgUf.addEventListener("input", () => {
    cfgUf.value = cfgUf.value.replace(/[^a-zA-Z]/g, "").toUpperCase().slice(0, 2);
  });

  btnCfgCep.addEventListener("click", async () => {
    const digitos = cfgCep.value.replace(/\D/g, "");
    if (digitos.length !== 8) {
      mostrarToast("Informe um CEP com 8 dígitos.", "aviso");
      return;
    }
    btnCfgCep.disabled = true;
    btnCfgCep.textContent = "...";
    try {
      const resp = await fetch(`https://viacep.com.br/ws/${digitos}/json/`);
      const dados = await resp.json();
      if (dados.erro) {
        mostrarToast("CEP não encontrado no ViaCEP.", "aviso");
        return;
      }
      if (dados.logradouro) cfgLogradouro.value = dados.logradouro;
      if (dados.localidade) cfgCidade.value = dados.localidade;
      if (dados.uf) cfgUf.value = String(dados.uf).toUpperCase().slice(0, 2);
      mostrarToast("Endereço atualizado pelo CEP.", "sucesso");
    } catch {
      mostrarToast("Não foi possível consultar o ViaCEP agora.", "aviso");
    } finally {
      btnCfgCep.disabled = false;
      btnCfgCep.textContent = "Buscar";
    }
  });

  async function carregarEmpresa() {
    const emp = await apiRequest("/empresas/minha", { auth: true });
    cfgNomeFantasia.value = emp.nome_fantasia || "";
    cfgCnpj.value = emp.cnpj || "";
    cfgGoogleLink.value = emp.link_google_review || "";
    cfgCep.value = emp.cep || "";
    cfgLogradouro.value = emp.logradouro || "";
    cfgCidade.value = emp.cidade || "";
    cfgUf.value = emp.uf || "";
  }

  formEmpresa.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    const nomeFantasia = cfgNomeFantasia.value.trim();
    const linkGoogle = cfgGoogleLink.value.trim();

    if (!nomeFantasia || !linkGoogle) {
      mostrarToast("Nome fantasia e link do Google são obrigatórios.", "aviso");
      return;
    }

    btnSalvarEmpresa.disabled = true;
    btnSalvarEmpresa.textContent = "Salvando...";
    try {
      const atualizada = await apiRequest("/empresas/minha", {
        method: "PUT",
        body: {
          nome_fantasia: nomeFantasia,
          link_google_review: linkGoogle,
          cep: cfgCep.value.trim() || null,
          logradouro: cfgLogradouro.value.trim() || null,
          cidade: cfgCidade.value.trim() || null,
          uf: cfgUf.value.trim().toUpperCase() || null,
        },
        auth: true,
      });

      const novoNome = atualizada.nome_fantasia || nomeFantasia;
      headerEmpresa.textContent = novoNome;
      atualizarEmpresaNaSessao(novoNome);
      waMensagem.value = `Agradecemos pela sua visita à ${novoNome}. Como foi o seu atendimento hoje?`;
      atualizarPreviewWhatsapp();
      mostrarToast("Configurações da empresa salvas!", "sucesso");
    } catch (erro) {
      mostrarToast(erro.message, "erro");
    } finally {
      btnSalvarEmpresa.disabled = false;
      btnSalvarEmpresa.textContent = "Salvar Configurações da Empresa";
    }
  });

  async function carregarUsuarios() {
    const lista = await apiRequest("/usuario/usuarios", { auth: true });
    const usuarios = Array.isArray(lista) ? lista : [];
    tbodyUsuarios.innerHTML = "";

    if (usuarios.length === 0) {
      tbodyUsuarios.innerHTML = `
        <tr>
          <td colspan="3" class="tabela-vazia">Nenhum usuário encontrado.</td>
        </tr>
      `;
      return;
    }

    usuarios.forEach((u) => {
      const tr = document.createElement("tr");

      const tdUser = document.createElement("td");
      const nome = document.createElement("strong");
      nome.className = "celula-cliente-nome";
      nome.textContent = u.nome;
      const email = document.createElement("span");
      email.className = "celula-sub";
      email.textContent = u.email;
      tdUser.appendChild(nome);
      tdUser.appendChild(email);

      const tdPerfil = document.createElement("td");
      const badge = document.createElement("span");
      badge.className = u.perfil === "ADMIN" ? "badge badge-info" : "badge badge-neutro";
      badge.textContent = u.perfil;
      tdPerfil.appendChild(badge);

      const tdAcao = document.createElement("td");
      if (u.id_usuario === usuario.id_usuario) {
        const voce = document.createElement("span");
        voce.className = "celula-sub";
        voce.textContent = "Sessão atual";
        tdAcao.appendChild(voce);
      } else if (isAdmin) {
        const btnDel = document.createElement("button");
        btnDel.type = "button";
        btnDel.className = "btn btn-danger-ghost btn-sm";
        btnDel.textContent = "Excluir";
        btnDel.addEventListener("click", async () => {
          if (!window.confirm(`Remover o usuário "${u.nome}"?`)) return;
          try {
            await apiRequest(`/usuario/delete/${u.id_usuario}`, {
              method: "DELETE",
              auth: true,
            });
            mostrarToast("Usuário removido.", "sucesso");
            await carregarUsuarios();
          } catch (erro) {
            mostrarToast(erro.message, "erro");
          }
        });
        tdAcao.appendChild(btnDel);
      } else {
        const bloqueado = document.createElement("span");
        bloqueado.className = "celula-sub";
        bloqueado.textContent = "Somente ADMIN";
        tdAcao.appendChild(bloqueado);
      }

      tr.appendChild(tdUser);
      tr.appendChild(tdPerfil);
      tr.appendChild(tdAcao);
      tbodyUsuarios.appendChild(tr);
    });
  }

  formUsuario.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    const nome = usrNome.value.trim();
    const email = usrEmail.value.trim();
    const senha = usrSenha.value;
    const perfil = usrPerfil.value;

    if (!nome || !email || !senha) {
      mostrarToast("Preencha nome, e-mail e senha do usuário.", "aviso");
      return;
    }

    if (senha.length < 6) {
      mostrarToast("A senha deve ter pelo menos 6 caracteres.", "aviso");
      return;
    }

    btnCriarUsuario.disabled = true;
    try {
      await apiRequest("/usuario/", {
        method: "POST",
        body: {
          id_empresa: usuario.id_empresa,
          nome,
          email,
          senha,
          perfil,
        },
        auth: true,
      });
      formUsuario.reset();
      mostrarToast("Usuário adicionado à equipe!", "sucesso");
      await carregarUsuarios();
    } catch (erro) {
      mostrarToast(erro.message, "erro");
    } finally {
      btnCriarUsuario.disabled = false;
    }
  });

  // --------------------------------------------------------------------------
  // Filtros da Ouvidoria & Carregamento Geral
  // --------------------------------------------------------------------------
  let timerBusca = null;
  inputBusca.addEventListener("input", () => {
    buscaAtual = inputBusca.value;
    clearTimeout(timerBusca);
    timerBusca = setTimeout(() => {
      carregarNegativas().catch((erro) => exibirErro(erro.message));
    }, 280);
  });

  selectFiltroProf.addEventListener("change", () => {
    profissionalFiltroAtual = selectFiltroProf.value;
    carregarNegativas().catch((erro) => exibirErro(erro.message));
  });

  botoesFiltro.forEach((botao) => {
    botao.addEventListener("click", () => {
      botoesFiltro.forEach((b) => b.classList.remove("ativo"));
      botao.classList.add("ativo");
      statusFiltroAtual = botao.dataset.status || "PENDENTE";
      carregarNegativas().catch((erro) => exibirErro(erro.message));
    });
  });

  async function carregarTudo() {
    limparErro();
    try {
      await Promise.all([
        carregarMetricas(),
        carregarNegativas(),
        carregarProfissionais(),
        carregarCampanhas(),
        carregarEmpresa(),
        carregarUsuarios(),
      ]);
    } catch (erro) {
      exibirErro(erro.message);
      mostrarToast(erro.message, "erro");
    }
  }

  btnAtualizar.addEventListener("click", () => {
    carregarTudo();
  });

  btnSair.addEventListener("click", () => {
    limparSessao();
    window.location.href = "index.html";
  });

  carregarTudo();
});
