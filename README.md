# Sistema de Gestão de Prova Social e Reputação Local (TCC)

Projeto SaaS B2B para gestão de reputação online (Google Meu Negócio), cálculo de NPS (escala 1–5) e ouvidoria interna privada.

## Estrutura do Projeto

```text
tcc-reputação-local/
├── app/
│   ├── database.py         # Conexão MySQL (com fallback automático para SQLite local)
│   ├── main.py             # Inicialização da API FastAPI e carga de dados demo
│   ├── model/              # 1 arquivo por tabela (empresa, usuario, profissional, campanha, avaliacao)
│   ├── schema/             # Schemas Pydantic de validação
│   └── route/              # Rotas da API (auth, empresa, avaliacao, usuario, profissional, campanha)
├── database/               # Scripts SQL puros (schema.sql e seed.sql)
├── frontend-web/           # Painel do gestor e página pública de avaliação (HTML/CSS/JS)
├── app-android/            # Aplicativo Android em Kotlin (Modo Totem e Painel Gestor)
├── app.py                  # Inicializador único (API + Front-end Web)
├── .env                    # Variáveis do banco MySQL e segredo JWT
└── requirements.txt        # Dependências Python
```

## Como Executar

Na raiz do projeto, execute apenas:

```powershell
python app.py
```

* **API / Swagger:** `http://127.0.0.1:8000/docs`
* **Painel Web:** `http://127.0.0.1:5500/index.html`
* **Avaliação Pública:** `http://127.0.0.1:5500/avaliar.html?empresa=1`
* **Login demo:** `admin@sorrisopleno.com.br` / `admin123`
* **App Android:** abra a pasta `app-android/` no Android Studio e clique em **Run** (`▶`).

*(Se o MySQL Server estiver rodando na máquina com as credenciais do arquivo `.env`, a API usa o MySQL automaticamente; caso contrário, usa o banco local `reputacao_local.db` para que você consiga testar tudo imediatamente.)*
