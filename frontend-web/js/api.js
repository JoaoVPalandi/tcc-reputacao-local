/**
 * Módulo central de comunicação com a API REST (FastAPI) usando fetch().
 * Gerencia token JWT no localStorage, tratamento padronizado de erros e toasts globais.
 */

const CHAVE_TOKEN = "reputacao_jwt_token";
const CHAVE_USUARIO = "reputacao_usuario";

function obterApiBaseUrl() {
  const salvo = localStorage.getItem("api_base_url");
  if (salvo && salvo.trim()) {
    return salvo.trim().replace(/\/+$/, "");
  }
  return "http://127.0.0.1:8000";
}

function getToken() {
  return localStorage.getItem(CHAVE_TOKEN);
}

function getUsuario() {
  const bruto = localStorage.getItem(CHAVE_USUARIO);
  if (!bruto) return null;
  try {
    return JSON.parse(bruto);
  } catch {
    return null;
  }
}

function salvarSessao(loginResponse) {
  localStorage.setItem(CHAVE_TOKEN, loginResponse.access_token);
  localStorage.setItem(CHAVE_USUARIO, JSON.stringify(loginResponse.usuario));
}

function atualizarEmpresaNaSessao(nomeFantasia) {
  const usuario = getUsuario();
  if (!usuario) return;
  usuario.nome_fantasia_empresa = nomeFantasia;
  localStorage.setItem(CHAVE_USUARIO, JSON.stringify(usuario));
}

function limparSessao() {
  localStorage.removeItem(CHAVE_TOKEN);
  localStorage.removeItem(CHAVE_USUARIO);
}

/**
 * Exibe um toast flutuante no canto inferior direito.
 * @param {string} mensagem Texto exibido no toast
 * @param {"sucesso"|"erro"|"aviso"|"info"} tipo Estilo visual do toast
 * @param {number} duracaoMs Tempo até fechar automaticamente
 */
function mostrarToast(mensagem, tipo = "info", duracaoMs = 3600) {
  if (typeof document === "undefined") return;

  let container = document.getElementById("toast-container");
  if (!container) {
    container = document.createElement("div");
    container.id = "toast-container";
    container.className = "toast-container";
    container.setAttribute("aria-live", "polite");
    document.body.appendChild(container);
  }

  const tiposValidos = ["sucesso", "erro", "aviso", "info"];
  const classeTipo = tiposValidos.includes(tipo) ? `toast-${tipo}` : "toast-info";

  const toast = document.createElement("div");
  toast.className = `toast ${classeTipo}`;
  toast.setAttribute("role", "status");

  const spanTexto = document.createElement("span");
  spanTexto.className = "toast-texto";
  spanTexto.textContent = mensagem;

  const btnFechar = document.createElement("button");
  btnFechar.type = "button";
  btnFechar.className = "toast-fechar";
  btnFechar.setAttribute("aria-label", "Fechar notificação");
  btnFechar.textContent = "×";

  const remover = () => {
    if (toast.dataset.removido) return;
    toast.dataset.removido = "1";
    toast.classList.add("saindo");
    setTimeout(() => toast.remove(), 220);
  };

  btnFechar.addEventListener("click", remover);
  toast.appendChild(spanTexto);
  toast.appendChild(btnFechar);
  container.appendChild(toast);

  if (duracaoMs > 0) {
    setTimeout(remover, duracaoMs);
  }
}

/**
 * Executa requisição HTTP JSON para a API.
 * @param {string} caminho Caminho relativo da rota (ex.: "/auth/login")
 * @param {object} opcoes Configurações adicionais ({ method, body, auth })
 */
async function apiRequest(caminho, opcoes = {}) {
  const { method = "GET", body = null, auth = false } = opcoes;
  const headers = {
    Accept: "application/json",
  };

  if (body !== null) {
    headers["Content-Type"] = "application/json";
  }

  if (auth) {
    const token = getToken();
    if (!token) {
      limparSessao();
      window.location.href = "index.html";
      throw new Error("Sessão ausente. Faça login novamente.");
    }
    headers["Authorization"] = `Bearer ${token}`;
  }

  let resposta;
  try {
    resposta = await fetch(`${obterApiBaseUrl()}${caminho}`, {
      method,
      headers,
      body: body !== null ? JSON.stringify(body) : null,
    });
  } catch {
    throw new Error(
      `Não foi possível conectar ao servidor da API (${obterApiBaseUrl()}). Verifique se o Uvicorn está em execução.`
    );
  }

  let payload = null;
  const contentType = resposta.headers.get("content-type") || "";
  if (contentType.includes("application/json")) {
    payload = await resposta.json().catch(() => null);
  }

  if (!resposta.ok) {
    if (resposta.status === 401 && auth) {
      limparSessao();
      window.location.href = "index.html";
    }
    let detalhe = `Erro HTTP ${resposta.status} ao consultar ${caminho}.`;
    if (payload) {
      if (typeof payload.detail === "string") {
        detalhe = payload.detail;
      } else if (Array.isArray(payload.detail)) {
        detalhe = payload.detail
          .map((item) => (item && item.msg ? item.msg : JSON.stringify(item)))
          .join(" | ");
      } else if (payload.message) {
        detalhe = payload.message;
      } else {
        detalhe = JSON.stringify(payload);
      }
    }
    throw new Error(detalhe);
  }

  return payload;
}
