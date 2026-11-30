/**
 * Formulário Integrado de Pesquisa de Usabilidade (`usabilidade.html`).
 * Armazena respostas localmente no navegador (`localStorage`) sem alterar o schema SQL.
 */

const CHAVE_USABILIDADE = "reputacao_usabilidade_respostas";

const PERGUNTAS_ESCALA = [
  { id: "q1", rotulo: "1. Foi fácil entender o que fazer ao abrir a avaliação" },
  { id: "q2", rotulo: "2. Botões, estrelas e textos têm tamanho confortável" },
  { id: "q3", rotulo: "3. Ficou clara a diferença entre Google e ouvidoria privada" },
  { id: "q4", rotulo: "4. Foi fácil ver o NPS e resolver pendências no Painel" },
  { id: "q5", rotulo: "5. Usaria o sistema no dia a dia sem treinamento longo" },
];

document.addEventListener("DOMContentLoaded", () => {
  const form = document.getElementById("form-usabilidade");
  const alertaErro = document.getElementById("alerta-usabilidade");
  const alertaSucesso = document.getElementById("sucesso-usabilidade");

  const inputParticipante = document.getElementById("usab-participante");
  const selectPerfil = document.getElementById("usab-perfil");
  const selectTarefa = document.getElementById("usab-tarefa");
  const inputTempo = document.getElementById("usab-tempo");
  const selectAutonomia = document.getElementById("usab-autonomia");

  const inputMaisFacil = document.getElementById("usab-mais-facil");
  const inputDuvidas = document.getElementById("usab-duvidas");
  const inputMelhorias = document.getElementById("usab-melhorias");

  const kpiTotal = document.getElementById("usab-kpi-total");
  const kpiMedia = document.getElementById("usab-kpi-media");
  const kpiAutonomia = document.getElementById("usab-kpi-autonomia");
  const containerBarras = document.getElementById("usab-barras-criterios");
  const containerLista = document.getElementById("usab-lista-respostas");

  const btnExportar = document.getElementById("btn-exportar-usabilidade");
  const btnLimpar = document.getElementById("btn-limpar-usabilidade");

  const notasSelecionadas = {
    q1: null,
    q2: null,
    q3: null,
    q4: null,
    q5: null,
  };

  function carregarRespostas() {
    const bruto = localStorage.getItem(CHAVE_USABILIDADE);
    if (!bruto) return [];
    try {
      const parsed = JSON.parse(bruto);
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  }

  function salvarRespostas(lista) {
    localStorage.setItem(CHAVE_USABILIDADE, JSON.stringify(lista));
  }

  function exibirErro(msg) {
    alertaSucesso.classList.add("oculto");
    alertaErro.textContent = msg;
    alertaErro.classList.remove("oculto");
  }

  function exibirSucesso(msg) {
    alertaErro.classList.add("oculto");
    alertaSucesso.textContent = msg;
    alertaSucesso.classList.remove("oculto");
  }

  function limparAlertas() {
    alertaErro.classList.add("oculto");
    alertaSucesso.classList.add("oculto");
  }

  function atualizarBotoesEscala() {
    document.querySelectorAll(".escala-btn").forEach((btn) => {
      const qid = btn.dataset.pergunta;
      const val = Number(btn.dataset.valor);
      btn.classList.toggle("ativa", notasSelecionadas[qid] === val);
    });
  }

  document.querySelectorAll(".escala-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      const qid = btn.dataset.pergunta;
      const val = Number(btn.dataset.valor);
      notasSelecionadas[qid] = val;
      atualizarBotoesEscala();
    });
  });

  function formatarDecimal(valor, casas = 2) {
    return Number(valor || 0).toLocaleString("pt-BR", {
      minimumFractionDigits: casas,
      maximumFractionDigits: casas,
    });
  }

  function renderizarResumo() {
    const lista = carregarRespostas();
    const total = lista.length;

    kpiTotal.textContent = String(total);

    if (total === 0) {
      kpiMedia.textContent = "0,00 / 5";
      kpiAutonomia.textContent = "0%";
    } else {
      let somaNotas = 0;
      let qtdNotas = 0;
      let qtdSim = 0;

      lista.forEach((item) => {
        if (item.autonomia === "Sim") qtdSim += 1;
        PERGUNTAS_ESCALA.forEach((p) => {
          const v = Number(item.notas?.[p.id] || 0);
          if (v >= 1 && v <= 5) {
            somaNotas += v;
            qtdNotas += 1;
          }
        });
      });

      const mediaGeral = qtdNotas > 0 ? somaNotas / qtdNotas : 0;
      const pctSim = Math.round((qtdSim / total) * 100);

      kpiMedia.textContent = `${formatarDecimal(mediaGeral, 2)} / 5`;
      kpiAutonomia.textContent = `${pctSim}%`;
    }

    // Barras por critério
    containerBarras.innerHTML = "";
    PERGUNTAS_ESCALA.forEach((p) => {
      let soma = 0;
      let cont = 0;
      lista.forEach((item) => {
        const v = Number(item.notas?.[p.id] || 0);
        if (v >= 1 && v <= 5) {
          soma += v;
          cont += 1;
        }
      });
      const media = cont > 0 ? soma / cont : 0;
      const pct = Math.round((media / 5) * 100);

      const linha = document.createElement("div");
      linha.className = "usab-barra-linha";

      const topo = document.createElement("div");
      topo.className = "usab-barra-topo";

      const spanRotulo = document.createElement("span");
      spanRotulo.textContent = p.rotulo;

      const spanValor = document.createElement("strong");
      spanValor.className = "tabular";
      spanValor.textContent = cont > 0 ? `${formatarDecimal(media, 1)} / 5` : "--";

      topo.appendChild(spanRotulo);
      topo.appendChild(spanValor);

      const trilha = document.createElement("div");
      trilha.className = "usab-barra-trilha";

      const barra = document.createElement("div");
      barra.className = "usab-barra-preenchida";
      barra.style.width = `${pct}%`;
      trilha.appendChild(barra);

      linha.appendChild(topo);
      linha.appendChild(trilha);
      containerBarras.appendChild(linha);
    });

    // Lista das respostas
    containerLista.innerHTML = "";
    if (total === 0) {
      const vazio = document.createElement("div");
      vazio.className = "usab-vazio";
      vazio.textContent = "Nenhuma avaliação de usabilidade registrada ainda neste navegador.";
      containerLista.appendChild(vazio);
      return;
    }

    [...lista].reverse().forEach((item) => {
      const card = document.createElement("article");
      card.className = "usab-resposta-card";

      const topo = document.createElement("div");
      topo.className = "usab-resposta-topo";

      const titulo = document.createElement("strong");
      titulo.textContent = `${item.participante} • ${item.tarefa}`;

      const badge = document.createElement("span");
      badge.className =
        item.autonomia === "Sim"
          ? "badge badge-resolvido"
          : item.autonomia === "Não"
            ? "badge badge-pendente"
            : "badge badge-neutro";
      badge.textContent = `Sozinho: ${item.autonomia}`;

      topo.appendChild(titulo);
      topo.appendChild(badge);

      const valores = PERGUNTAS_ESCALA.map((p) => Number(item.notas?.[p.id] || 0));
      const mediaItem =
        valores.reduce((acc, v) => acc + v, 0) / PERGUNTAS_ESCALA.length;

      const meta = document.createElement("div");
      meta.className = "usab-resposta-meta tabular";
      meta.textContent = `${item.perfil} • Tempo: ${item.tempo}s • Média: ${formatarDecimal(mediaItem, 1)} / 5`;

      card.appendChild(topo);
      card.appendChild(meta);

      if (item.mais_facil) {
        const p1 = document.createElement("p");
        p1.className = "usab-resposta-texto";
        p1.textContent = `Mais fácil: ${item.mais_facil}`;
        card.appendChild(p1);
      }
      if (item.duvidas) {
        const p2 = document.createElement("p");
        p2.className = "usab-resposta-texto";
        p2.textContent = `Dúvidas: ${item.duvidas}`;
        card.appendChild(p2);
      }
      if (item.melhorias) {
        const p3 = document.createElement("p");
        p3.className = "usab-resposta-texto";
        p3.textContent = `Sugestão: ${item.melhorias}`;
        card.appendChild(p3);
      }

      containerLista.appendChild(card);
    });
  }

  form.addEventListener("submit", (evento) => {
    evento.preventDefault();
    limparAlertas();

    const participante = inputParticipante.value.trim();
    const perfil = selectPerfil.value;
    const tarefa = selectTarefa.value;
    const tempo = Number.parseInt(inputTempo.value, 10);
    const autonomia = selectAutonomia.value;

    if (!participante) {
      exibirErro("Informe o nome ou identificação do participante.");
      inputParticipante.focus();
      return;
    }

    if (!Number.isInteger(tempo) || tempo <= 0) {
      exibirErro("Informe um tempo válido em segundos (maior que zero).");
      inputTempo.focus();
      return;
    }

    const faltaNota = PERGUNTAS_ESCALA.some((p) => !notasSelecionadas[p.id]);
    if (faltaNota) {
      exibirErro("Selecione uma nota de 1 a 5 para todas as 5 afirmações.");
      return;
    }

    const registro = {
      id: Date.now(),
      participante,
      perfil,
      tarefa,
      tempo,
      autonomia,
      notas: { ...notasSelecionadas },
      mais_facil: inputMaisFacil.value.trim(),
      duvidas: inputDuvidas.value.trim(),
      melhorias: inputMelhorias.value.trim(),
      registrado_em: new Date().toISOString(),
    };

    const lista = carregarRespostas();
    lista.push(registro);
    salvarRespostas(lista);

    form.reset();
    Object.keys(notasSelecionadas).forEach((k) => {
      notasSelecionadas[k] = null;
    });
    atualizarBotoesEscala();
    renderizarResumo();
    exibirSucesso(`Resposta de "${participante}" registrada com sucesso.`);
  });

  btnExportar.addEventListener("click", () => {
    const lista = carregarRespostas();
    const blob = new Blob([JSON.stringify(lista, null, 2)], {
      type: "application/json;charset=utf-8",
    });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "respostas_usabilidade_tcc.json";
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  });

  btnLimpar.addEventListener("click", () => {
    localStorage.removeItem(CHAVE_USABILIDADE);
    limparAlertas();
    renderizarResumo();
  });

  renderizarResumo();
});
