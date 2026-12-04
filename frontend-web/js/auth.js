/**
 * Lógica de autenticação e criação de conta (`index.html`).
 * Consome POST /auth/login e POST /auth/registrar, além de ViaCEP para preenchimento de endereço.
 */

document.addEventListener("DOMContentLoaded", () => {
  // Se já existe sessão válida armazenada, direciona direto ao painel
  if (getToken() && getUsuario()) {
    window.location.href = "dashboard.html";
    return;
  }

  // Abas Entrar / Criar Conta
  const tabEntrar = document.getElementById("tab-entrar");
  const tabRegistrar = document.getElementById("tab-registrar");
  const painelEntrar = document.getElementById("painel-entrar");
  const painelRegistrar = document.getElementById("painel-registrar");

  // Simulador visual do diagrama de triagem
  const simBotoes = document.querySelectorAll(".sim-btn");
  const ramoPromotor = document.getElementById("ramo-promotor");
  const ramoDetrator = document.getElementById("ramo-detrator");
  const conectorPromotor = document.getElementById("conector-promotor");
  const conectorDetrator = document.getElementById("conector-detrator");

  // Formulário de Login
  const formLogin = document.getElementById("form-login");
  const inputEmail = document.getElementById("email");
  const inputSenha = document.getElementById("senha");
  const alertaLogin = document.getElementById("alerta-login");
  const btnEntrar = document.getElementById("btn-entrar");
  const btnDemo = document.getElementById("btn-demo");

  // Formulário de Cadastro (Criar Conta)
  const formRegistro = document.getElementById("form-registro");
  const alertaRegistro = document.getElementById("alerta-registro");
  const regEmpresa = document.getElementById("reg-empresa");
  const regCnpj = document.getElementById("reg-cnpj");
  const regCep = document.getElementById("reg-cep");
  const btnBuscarCep = document.getElementById("btn-buscar-cep");
  const regLogradouro = document.getElementById("reg-logradouro");
  const regCidade = document.getElementById("reg-cidade");
  const regUf = document.getElementById("reg-uf");
  const regGoogleLink = document.getElementById("reg-google-link");
  const btnSugerirGoogle = document.getElementById("btn-sugerir-google");
  const regAdminNome = document.getElementById("reg-admin-nome");
  const regAdminEmail = document.getElementById("reg-admin-email");
  const regAdminSenha = document.getElementById("reg-admin-senha");
  const btnRegistrar = document.getElementById("btn-registrar");

  function alternarAba(aba) {
    const modoLogin = aba === "entrar";
    tabEntrar.classList.toggle("ativo", modoLogin);
    tabRegistrar.classList.toggle("ativo", !modoLogin);
    tabEntrar.setAttribute("aria-selected", String(modoLogin));
    tabRegistrar.setAttribute("aria-selected", String(!modoLogin));
    painelEntrar.classList.toggle("oculto", !modoLogin);
    painelRegistrar.classList.toggle("oculto", modoLogin);
  }

  tabEntrar.addEventListener("click", () => alternarAba("entrar"));
  tabRegistrar.addEventListener("click", () => alternarAba("registrar"));

  function atualizarSimulador(tipo) {
    const isPromotor = tipo === "promotor";
    simBotoes.forEach((btn) => {
      btn.classList.toggle("ativo", btn.dataset.sim === tipo);
    });
    ramoPromotor.classList.toggle("ativo", isPromotor);
    conectorPromotor.classList.toggle("ativo", isPromotor);
    ramoDetrator.classList.toggle("ativo", !isPromotor);
    conectorDetrator.classList.toggle("ativo", !isPromotor);
  }

  simBotoes.forEach((btn) => {
    btn.addEventListener("click", () => atualizarSimulador(btn.dataset.sim || "promotor"));
  });
  ramoPromotor.addEventListener("click", () => atualizarSimulador("promotor"));
  ramoDetrator.addEventListener("click", () => atualizarSimulador("detrator"));

  function exibirErro(elemento, mensagem) {
    elemento.textContent = mensagem;
    elemento.classList.remove("oculto");
  }

  function limparErro(elemento) {
    elemento.textContent = "";
    elemento.classList.add("oculto");
  }

  // Máscaras de CNPJ e CEP
  function formatarCnpj(valor) {
    const d = valor.replace(/\D/g, "").slice(0, 14);
    if (d.length <= 2) return d;
    if (d.length <= 5) return `${d.slice(0, 2)}.${d.slice(2)}`;
    if (d.length <= 8) return `${d.slice(0, 2)}.${d.slice(2, 5)}.${d.slice(5)}`;
    if (d.length <= 12) return `${d.slice(0, 2)}.${d.slice(2, 5)}.${d.slice(5, 8)}/${d.slice(8)}`;
    return `${d.slice(0, 2)}.${d.slice(2, 5)}.${d.slice(5, 8)}/${d.slice(8, 12)}-${d.slice(12)}`;
  }

  function formatarCep(valor) {
    const d = valor.replace(/\D/g, "").slice(0, 8);
    if (d.length <= 5) return d;
    return `${d.slice(0, 5)}-${d.slice(5)}`;
  }

  regCnpj.addEventListener("input", () => {
    regCnpj.value = formatarCnpj(regCnpj.value);
  });

  regUf.addEventListener("input", () => {
    regUf.value = regUf.value.replace(/[^a-zA-Z]/g, "").toUpperCase().slice(0, 2);
  });

  let ultimoCepConsultado = "";
  async function consultarViaCep(silencioso = false) {
    const digitos = regCep.value.replace(/\D/g, "");
    if (digitos.length !== 8) {
      if (!silencioso) {
        mostrarToast("Digite um CEP completo com 8 dígitos.", "aviso");
      }
      return;
    }
    if (silencioso && digitos === ultimoCepConsultado) return;
    ultimoCepConsultado = digitos;

    btnBuscarCep.disabled = true;
    btnBuscarCep.textContent = "...";
    try {
      const resp = await fetch(`https://viacep.com.br/ws/${digitos}/json/`);
      if (!resp.ok) throw new Error("Falha ao consultar ViaCEP");
      const dados = await resp.json();
      if (dados.erro) {
        mostrarToast("CEP não encontrado na base ViaCEP.", "aviso");
        return;
      }
      if (dados.logradouro) regLogradouro.value = dados.logradouro;
      if (dados.localidade) regCidade.value = dados.localidade;
      if (dados.uf) regUf.value = String(dados.uf).toUpperCase().slice(0, 2);
      mostrarToast("Endereço preenchido automaticamente pelo CEP.", "sucesso");
    } catch {
      if (!silencioso) {
        mostrarToast("Não foi possível consultar o ViaCEP agora. Preencha o endereço manualmente.", "aviso");
      }
    } finally {
      btnBuscarCep.disabled = false;
      btnBuscarCep.textContent = "Buscar";
    }
  }

  regCep.addEventListener("input", () => {
    regCep.value = formatarCep(regCep.value);
    const digitos = regCep.value.replace(/\D/g, "");
    if (digitos.length === 8) {
      consultarViaCep(true);
    }
  });

  btnBuscarCep.addEventListener("click", () => consultarViaCep(false));

  btnSugerirGoogle.addEventListener("click", () => {
    const nome = regEmpresa.value.trim() || "Minha Empresa";
    const slug = nome
      .toLowerCase()
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .replace(/[^a-z0-9]+/g, "-")
      .replace(/(^-|-$)/g, "");
    regGoogleLink.value = `https://g.page/r/${slug || "minha-empresa"}/review`;
    mostrarToast("Sugestão de link Google preenchida.", "info");
  });

  // Botão rápido da conta demo
  btnDemo.addEventListener("click", () => {
    limparErro(alertaLogin);
    inputEmail.value = "admin@sorrisopleno.com.br";
    inputSenha.value = "admin123";
    mostrarToast("Credenciais demo preenchidas. Clique em Acessar Dashboard.", "info");
    btnEntrar.focus();
  });

  // Envio do Login
  formLogin.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    limparErro(alertaLogin);

    const email = inputEmail.value.trim();
    const senha = inputSenha.value;

    if (!email || !senha) {
      exibirErro(alertaLogin, "Preencha o e-mail e a senha para continuar.");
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
      exibirErro(alertaLogin, erro.message);
      btnEntrar.disabled = false;
      btnEntrar.textContent = "Acessar Dashboard";
    }
  });

  // Envio do Cadastro (Criar Conta)
  formRegistro.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    limparErro(alertaRegistro);

    const nomeFantasia = regEmpresa.value.trim();
    const cnpj = regCnpj.value.trim();
    const linkGoogle = regGoogleLink.value.trim();
    const adminNome = regAdminNome.value.trim();
    const adminEmail = regAdminEmail.value.trim();
    const adminSenha = regAdminSenha.value;

    if (!nomeFantasia || !cnpj || !linkGoogle || !adminNome || !adminEmail || !adminSenha) {
      exibirErro(alertaRegistro, "Preencha todos os campos obrigatórios marcados com *.");
      return;
    }

    if (cnpj.replace(/\D/g, "").length !== 14) {
      exibirErro(alertaRegistro, "Informe um CNPJ válido com 14 dígitos.");
      regCnpj.focus();
      return;
    }

    if (adminSenha.length < 6) {
      exibirErro(alertaRegistro, "A senha do gestor deve ter pelo menos 6 caracteres.");
      regAdminSenha.focus();
      return;
    }

    btnRegistrar.disabled = true;
    btnRegistrar.textContent = "Criando conta...";

    try {
      const resposta = await apiRequest("/auth/registrar", {
        method: "POST",
        body: {
          nome_fantasia: nomeFantasia,
          cnpj,
          link_google_review: linkGoogle,
          cep: regCep.value.trim() || null,
          logradouro: regLogradouro.value.trim() || null,
          cidade: regCidade.value.trim() || null,
          uf: regUf.value.trim().toUpperCase() || null,
          admin_nome: adminNome,
          admin_email: adminEmail,
          admin_senha: adminSenha,
        },
      });

      salvarSessao(resposta);
      mostrarToast("Conta criada com sucesso! Redirecionando para o painel...", "sucesso");
      window.location.href = "dashboard.html";
    } catch (erro) {
      exibirErro(alertaRegistro, erro.message);
      btnRegistrar.disabled = false;
      btnRegistrar.textContent = "Criar Conta e Entrar no Painel";
    }
  });
});
