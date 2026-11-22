/**
 * Painel Administrativo do Gestor (`dashboard.html`).
 * Consome GET /empresas/{id}/metricas, GET /avaliacoes/negativas e PATCH /avaliacoes/{id}/resolver.
 */

document.addEventListener("DOMContentLoaded", () => {
  const token = getToken();
  const usuario = getUsuario();

  if (!token || !usuario) {
    limparSessao();
    window.location.href = "index.html";
    return;
  }

  // Estado atual do painel
  let statusFiltroAtual = "PENDENTE";

  // Elementos do DOM
  const headerEmpresa = document.getElementById("header-empresa");
  const headerUsuario = document.getElementById("header-usuario");
  const linkTelaAvaliacao = document.getElementById("link-tela-avaliacao");
  const btnSair = document.getElementById("btn-sair");
  const alertaDashboard = document.getElementById("alerta-dashboard");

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

  const tbodyNegativas = document.getElementById("tabela-negativas-body");
  const botoesFiltro = document.querySelectorAll(".filtro-btn");
  const btnAtualizar = document.getElementById("btn-atualizar");

  // Elementos do Gerador WhatsApp
  const waNome = document.getElementById("wa-nome");
  const waTelefone = document.getElementById("wa-telefone");
  const waMensagem = document.getElementById("wa-mensagem");
  const btnAbrirWhatsapp = document.getElementById("btn-abrir-whatsapp");
  const btnCopiarLink = document.getElementById("btn-copiar-link");
  const waFeedback = document.getElementById("wa-feedback");
  const waUrlPublica = document.getElementById("wa-url-publica");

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

  function classificarZonaNps(nps, total) {
    if (total === 0) return { texto: "Sem dados", classe: "badge-neutro" };
    if (nps >= 75) return { texto: "Excelência", classe: "badge-resolvido" };
    if (nps >= 50) return { texto: "Qualidade", classe: "badge-resolvido" };
    if (nps >= 0) return { texto: "Aperfeiçoamento", classe: "badge-neutro" };
    return { texto: "Zona Crítica", classe: "badge-pendente" };
  }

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
      await carregarTudo();
    } catch (erro) {
      exibirErro(erro.message);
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

    const itens = await apiRequest(
      `/avaliacoes/negativas?status=${encodeURIComponent(statusFiltroAtual)}`,
      { auth: true }
    );

    tbodyNegativas.innerHTML = "";

    if (!itens || itens.length === 0) {
      const tr = document.createElement("tr");
      const td = document.createElement("td");
      td.colSpan = 7;
      td.className = "tabela-vazia";
      td.textContent =
        statusFiltroAtual === "PENDENTE"
          ? "Nenhum feedback negativo pendente de tratativa."
          : "Nenhum registro encontrado para este filtro.";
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

      // 5. Origem (Profissional / Campanha)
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

  async function carregarTudo() {
    limparErro();
    try {
      await Promise.all([carregarMetricas(), carregarNegativas()]);
    } catch (erro) {
      exibirErro(erro.message);
    }
  }

  // --------------------------------------------------------------------------
  // Gerador de Link Pós-Atendimento (WhatsApp)
  // --------------------------------------------------------------------------
  function construirUrlPublicaAvaliacao() {
    const urlBase = new URL(
      `avaliar.html?empresa=${usuario.id_empresa}&campanha=whatsapp-pos-consulta`,
      window.location.href
    );
    return urlBase.href;
  }

  function atualizarPreviewWhatsapp() {
    const urlAvaliacao = construirUrlPublicaAvaliacao();
    waUrlPublica.textContent = urlAvaliacao;

    const nome = waNome.value.trim();
    const saudacao = nome ? `Olá, ${nome}!` : "Olá!";
    const textoBase = waMensagem.value.trim();
    const mensagemCompleta = `${saudacao} ${textoBase}\n\nAvalie em menos de 30 segundos:\n${urlAvaliacao}`;

    const digitos = waTelefone.value.replace(/\D/g, "");
    const numeroDestino = digitos.length >= 10
      ? (digitos.startsWith("55") ? digitos : `55${digitos}`)
      : "";

    const caminhoWa = numeroDestino
      ? `https://wa.me/${numeroDestino}?text=${encodeURIComponent(mensagemCompleta)}`
      : `https://wa.me/?text=${encodeURIComponent(mensagemCompleta)}`;

    btnAbrirWhatsapp.href = caminhoWa;
  }

  waMensagem.value = `Agradecemos pela sua visita à ${usuario.nome_fantasia_empresa}. Como foi o seu atendimento hoje?`;
  atualizarPreviewWhatsapp();

  waNome.addEventListener("input", atualizarPreviewWhatsapp);
  waTelefone.addEventListener("input", atualizarPreviewWhatsapp);
  waMensagem.addEventListener("input", atualizarPreviewWhatsapp);

  btnCopiarLink.addEventListener("click", async () => {
    const url = construirUrlPublicaAvaliacao();
    try {
      await navigator.clipboard.writeText(url);
      waFeedback.textContent = "Link de avaliação copiado para a área de transferência.";
      waFeedback.classList.remove("oculto");
      setTimeout(() => waFeedback.classList.add("oculto"), 3000);
    } catch {
      waFeedback.textContent = `Copie manualmente o link: ${url}`;
      waFeedback.classList.remove("oculto");
    }
  });

  // Eventos de filtro e sessão
  botoesFiltro.forEach((botao) => {
    botao.addEventListener("click", () => {
      botoesFiltro.forEach((b) => b.classList.remove("ativo"));
      botao.classList.add("ativo");
      statusFiltroAtual = botao.dataset.status || "PENDENTE";
      carregarNegativas().catch((erro) => exibirErro(erro.message));
    });
  });

  btnAtualizar.addEventListener("click", () => {
    carregarTudo();
  });

  btnSair.addEventListener("click", () => {
    limparSessao();
    window.location.href = "index.html";
  });

  carregarTudo();
});
