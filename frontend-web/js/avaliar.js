/**
 * Página Pública de Avaliação (`avaliar.html`).
 * Fluxo de triagem inteligente:
 *  - Notas 4 e 5 (Promotores): envia POST /avaliacoes e redireciona para o Google Meu Negócio.
 *  - Notas 1, 2 e 3 (Detratores): abre formulário interno de ouvidoria e envia POST /avaliacoes.
 */

const ROTULOS_NOTAS = {
  1: "1 — Muito ruim",
  2: "2 — Ruim",
  3: "3 — Regular",
  4: "4 — Bom",
  5: "5 — Excelente",
};

document.addEventListener("DOMContentLoaded", () => {
  const params = new URLSearchParams(window.location.search);
  const empresaParam = Number.parseInt(params.get("empresa") || "1", 10);
  const idEmpresa = Number.isInteger(empresaParam) && empresaParam > 0 ? empresaParam : 1;
  const codigoCampanha = (params.get("campanha") || "").trim() || null;

  let notaSelecionada = null;
  let envioEmAndamento = false;
  let idCampanhaResolvida = null;

  const nomeEmpresaTopo = document.getElementById("nome-empresa-topo");
  const subtituloCampanha = document.getElementById("subtitulo-campanha");
  const alertaAvaliar = document.getElementById("alerta-avaliar");

  const blocoColeta = document.getElementById("bloco-coleta");
  const grupoProfissional = document.getElementById("grupo-profissional");
  const selectProfissional = document.getElementById("select-profissional");
  const botoesEstrela = document.querySelectorAll(".estrela-btn");
  const legendaNota = document.getElementById("legenda-nota-selecionada");

  const formOuvidoria = document.getElementById("form-ouvidoria");
  const inputComentario = document.getElementById("comentario-interno");
  const inputNomeCliente = document.getElementById("nome-cliente");
  const inputTelefoneCliente = document.getElementById("telefone-cliente");
  const btnEnviarOuvidoria = document.getElementById("btn-enviar-ouvidoria");

  const blocoPromotor = document.getElementById("bloco-promotor");
  const contadorGoogle = document.getElementById("contador-google");
  const barraProgressoGoogle = document.getElementById("barra-progresso-google");
  const btnIrGoogle = document.getElementById("btn-ir-google");

  const blocoOuvidoriaConcluida = document.getElementById("bloco-ouvidoria-concluida");
  const numeroProtocolo = document.getElementById("numero-protocolo");

  function exibirErro(mensagem) {
    alertaAvaliar.textContent = mensagem;
    alertaAvaliar.classList.remove("oculto");
  }

  function limparErro() {
    alertaAvaliar.textContent = "";
    alertaAvaliar.classList.add("oculto");
  }

  function pintarEstrelas(notaLimite, fixa = false) {
    botoesEstrela.forEach((btn) => {
      const valor = Number(btn.dataset.nota);
      btn.classList.toggle("ativa", valor <= notaLimite);
      if (fixa) {
        btn.classList.toggle("selecionada", valor === notaLimite);
      }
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

  async function carregarDadosEmpresa() {
    const query = codigoCampanha
      ? `?campanha=${encodeURIComponent(codigoCampanha)}`
      : "";

    try {
      const dados = await apiRequest(`/empresas/${idEmpresa}/publico${query}`);
      nomeEmpresaTopo.textContent = dados.nome_fantasia;
      document.title = `Avaliar ${dados.nome_fantasia}`;

      if (dados.campanha) {
        idCampanhaResolvida = dados.campanha.id_campanha;
        subtituloCampanha.textContent = dados.campanha.titulo;
      }

      if (dados.profissionais && dados.profissionais.length > 0) {
        dados.profissionais.forEach((prof) => {
          const option = document.createElement("option");
          option.value = String(prof.id_profissional);
          option.textContent = prof.cargo_especialidade
            ? `${prof.nome} — ${prof.cargo_especialidade}`
            : prof.nome;
          selectProfissional.appendChild(option);
        });
        grupoProfissional.classList.remove("oculto");
      }
    } catch (erro) {
      nomeEmpresaTopo.textContent = "Empresa indisponível";
      exibirErro(erro.message);
      botoesEstrela.forEach((b) => {
        b.disabled = true;
      });
    }
  }

  async function enviarAvaliacao(payload) {
    return apiRequest("/avaliacoes", {
      method: "POST",
      body: payload,
    });
  }

  async function tratarPromotor(nota) {
    if (envioEmAndamento) return;
    envioEmAndamento = true;
    limparErro();
    formOuvidoria.classList.add("oculto");
    legendaNota.textContent = "Registrando sua avaliação...";

    botoesEstrela.forEach((b) => {
      b.disabled = true;
    });

    const idProfissional = selectProfissional.value
      ? Number(selectProfissional.value)
      : null;

    try {
      const resposta = await enviarAvaliacao({
        id_empresa: idEmpresa,
        nota,
        id_profissional: idProfissional,
        id_campanha: idCampanhaResolvida,
        codigo_campanha: idCampanhaResolvida ? null : codigoCampanha,
      });

      blocoColeta.classList.add("oculto");
      blocoPromotor.classList.remove("oculto");

      const linkGoogle = resposta.link_google_review || "#";
      btnIrGoogle.href = linkGoogle;

      // Contagem regressiva de 3s com barra de progresso visual
      let segundos = 3;
      contadorGoogle.textContent = String(segundos);
      barraProgressoGoogle.style.width = "100%";

      requestAnimationFrame(() => {
        barraProgressoGoogle.style.width = "66%";
      });

      const timer = setInterval(() => {
        segundos -= 1;
        if (segundos <= 0) {
          clearInterval(timer);
          barraProgressoGoogle.style.width = "0%";
          if (linkGoogle !== "#") {
            window.location.href = linkGoogle;
          }
          return;
        }
        contadorGoogle.textContent = String(segundos);
        barraProgressoGoogle.style.width = `${Math.round((segundos / 3) * 100)}%`;
      }, 1000);
    } catch (erro) {
      envioEmAndamento = false;
      botoesEstrela.forEach((b) => {
        b.disabled = false;
      });
      legendaNota.textContent = ROTULOS_NOTAS[nota];
      exibirErro(erro.message);
    }
  }

  botoesEstrela.forEach((botao) => {
    const nota = Number(botao.dataset.nota);

    botao.addEventListener("mouseenter", () => {
      if (!envioEmAndamento) pintarEstrelas(nota, false);
    });

    botao.addEventListener("mouseleave", () => {
      if (!envioEmAndamento) pintarEstrelas(notaSelecionada || 0, false);
    });

    botao.addEventListener("click", () => {
      if (envioEmAndamento) return;
      limparErro();
      notaSelecionada = nota;
      pintarEstrelas(nota, true);
      legendaNota.textContent = ROTULOS_NOTAS[nota];

      if (nota >= 4) {
        tratarPromotor(nota);
      } else {
        formOuvidoria.classList.remove("oculto");
        inputComentario.focus();
      }
    });
  });

  inputTelefoneCliente.addEventListener("input", () => {
    inputTelefoneCliente.value = formatarTelefoneInput(inputTelefoneCliente.value);
  });

  formOuvidoria.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    limparErro();

    if (!notaSelecionada || notaSelecionada > 3) {
      exibirErro("Selecione uma nota de 1 a 3 estrelas antes de enviar seu relato.");
      return;
    }

    const comentario = inputComentario.value.trim();
    if (!comentario) {
      exibirErro("Por favor, descreva brevemente o ocorrido para que possamos ajudar.");
      inputComentario.focus();
      return;
    }

    envioEmAndamento = true;
    btnEnviarOuvidoria.disabled = true;
    btnEnviarOuvidoria.textContent = "Enviando...";

    const idProfissional = selectProfissional.value
      ? Number(selectProfissional.value)
      : null;

    try {
      const resposta = await enviarAvaliacao({
        id_empresa: idEmpresa,
        nota: notaSelecionada,
        nome_cliente: inputNomeCliente.value.trim() || null,
        telefone_cliente: inputTelefoneCliente.value.trim() || null,
        comentario_interno: comentario,
        id_profissional: idProfissional,
        id_campanha: idCampanhaResolvida,
        codigo_campanha: idCampanhaResolvida ? null : codigoCampanha,
      });

      blocoColeta.classList.add("oculto");
      blocoOuvidoriaConcluida.classList.remove("oculto");
      numeroProtocolo.textContent = `#${resposta.id_avaliacao}`;
      mostrarToast(`Relato registrado com protocolo #${resposta.id_avaliacao}.`, "sucesso");
    } catch (erro) {
      envioEmAndamento = false;
      btnEnviarOuvidoria.disabled = false;
      btnEnviarOuvidoria.textContent = "Enviar Relato para a Gestão";
      exibirErro(erro.message);
    }
  });

  carregarDadosEmpresa();
});
