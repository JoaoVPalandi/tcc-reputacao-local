/**
 * Módulo central de comunicação com a API REST (FastAPI) usando fetch().
 * Gerencia token JWT no localStorage e tratamento padronizado de erros.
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

function limparSessao() {
  localStorage.removeItem(CHAVE_TOKEN);
  localStorage.removeItem(CHAVE_USUARIO);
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
    const detalhe =
      (payload && (payload.detail || payload.message)) ||
      `Erro HTTP ${resposta.status} ao consultar ${caminho}.`;
    throw new Error(typeof detalhe === "string" ? detalhe : JSON.stringify(detalhe));
  }

  return payload;
}
