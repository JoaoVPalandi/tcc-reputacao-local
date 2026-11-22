/**
 * Lógica de autenticação da tela de login (`index.html`).
 * Consome POST /auth/login e armazena JWT + dados do usuário no localStorage.
 */

document.addEventListener("DOMContentLoaded", () => {
  // Se já existe sessão válida armazenada, direciona direto ao painel
  if (getToken() && getUsuario()) {
    window.location.href = "dashboard.html";
    return;
  }

  const form = document.getElementById("form-login");
  const inputEmail = document.getElementById("email");
  const inputSenha = document.getElementById("senha");
  const alerta = document.getElementById("alerta-login");
  const btnEntrar = document.getElementById("btn-entrar");

  function exibirErro(mensagem) {
    alerta.textContent = mensagem;
    alerta.classList.remove("oculto");
  }

  function limparErro() {
    alerta.textContent = "";
    alerta.classList.add("oculto");
  }

  form.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    limparErro();

    const email = inputEmail.value.trim();
    const senha = inputSenha.value;

    if (!email || !senha) {
      exibirErro("Preencha o e-mail e a senha para continuar.");
      return;
    }

    btnEntrar.disabled = true;
    btnEntrar.textContent = "Autenticando...";

    try {
      const resposta = await apiRequest("/auth/login", {
        method: "POST",
        body: { email, senha },
      });

      salvarSessao(resposta);
      window.location.href = "dashboard.html";
    } catch (erro) {
      exibirErro(erro.message);
      btnEntrar.disabled = false;
      btnEntrar.textContent = "Acessar Dashboard";
    }
  });
});
