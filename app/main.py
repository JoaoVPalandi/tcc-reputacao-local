from datetime import datetime, timedelta

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from sqlalchemy import text

from app.database import Base, SessionLocal, engine
from app.model.avaliacao import AvaliacaoModel
from app.model.campanha import CampanhaModel
from app.model.empresa import EmpresaModel
from app.model.profissional import ProfissionalModel
from app.model.usuario import UsuarioModel
from app.route.auth import auth, gerar_hash
from app.route.avaliacao import avaliacao
from app.route.campanha import campanha
from app.route.empresa import empresa
from app.route.profissional import profissional
from app.route.usuario import usuario

# Cria as 5 tabelas no banco local SQLite
Base.metadata.create_all(bind=engine)


def _garantir_schema_sqlite_campanhas() -> None:
    """Migra constraint antiga UNIQUE(codigo_slug) para UNIQUE(id_empresa, codigo_slug) em bancos existentes."""
    with engine.connect() as conn:
        row = conn.execute(
            text("SELECT sql FROM sqlite_master WHERE type='table' AND name='campanhas_coleta'")
        ).fetchone()
        if not row or not row[0]:
            return
        sql_tabela = row[0]
        if "uq_campanha_empresa_slug" in sql_tabela or "UNIQUE (codigo_slug)" not in sql_tabela:
            return

    raw_conn = engine.raw_connection()
    try:
        cursor = raw_conn.cursor()
        cursor.execute("PRAGMA foreign_keys=OFF")
        cursor.execute("BEGIN")
        cursor.execute(
            """
            CREATE TABLE campanhas_coleta_nova (
                id_campanha INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                id_empresa INTEGER NOT NULL,
                titulo VARCHAR(120) NOT NULL,
                canal VARCHAR(20),
                codigo_slug VARCHAR(60) NOT NULL,
                ativa BOOLEAN,
                criado_em DATETIME,
                FOREIGN KEY(id_empresa) REFERENCES empresas (id_empresa) ON DELETE CASCADE,
                CONSTRAINT uq_campanha_empresa_slug UNIQUE (id_empresa, codigo_slug)
            )
            """
        )
        cursor.execute(
            """
            INSERT INTO campanhas_coleta_nova (id_campanha, id_empresa, titulo, canal, codigo_slug, ativa, criado_em)
            SELECT id_campanha, id_empresa, titulo, canal, codigo_slug, ativa, criado_em FROM campanhas_coleta
            """
        )
        cursor.execute("DROP TABLE campanhas_coleta")
        cursor.execute("ALTER TABLE campanhas_coleta_nova RENAME TO campanhas_coleta")
        cursor.execute("COMMIT")
        cursor.execute("PRAGMA foreign_keys=ON")
        cursor.close()
    except Exception:
        raw_conn.rollback()
        raise
    finally:
        raw_conn.close()


_garantir_schema_sqlite_campanhas()


def criar_dados_iniciais() -> None:
    """Popula dados de demonstração na primeira execução caso o banco esteja vazio."""
    db = SessionLocal()
    try:
        if db.query(EmpresaModel).count() > 0:
            return

        emp = EmpresaModel(
            nome_fantasia="Clínica Odontológica Sorriso Pleno",
            cnpj="12.345.678/0001-90",
            link_google_review="https://www.google.com/maps",
            cep="01310-100",
            logradouro="Av. Paulista, 1000",
            cidade="São Paulo",
            uf="SP",
        )
        db.add(emp)
        db.flush()

        admin = UsuarioModel(
            id_empresa=emp.id_empresa,
            nome="Mariana Ferreira",
            email="admin@sorrisopleno.com.br",
            senha_hash=gerar_hash("admin123"),
            perfil="ADMIN",
            ativo=True,
        )
        db.add(admin)

        prof1 = ProfissionalModel(id_empresa=emp.id_empresa, nome="Dra. Camila Duarte", cargo_especialidade="Ortodontia")
        prof2 = ProfissionalModel(id_empresa=emp.id_empresa, nome="Dr. Rafael Mendes", cargo_especialidade="Implantodontia")
        prof3 = ProfissionalModel(id_empresa=emp.id_empresa, nome="Juliana Costa", cargo_especialidade="Recepção e Atendimento")
        prof4 = ProfissionalModel(id_empresa=emp.id_empresa, nome="Dr. Bruno Carvalho", cargo_especialidade="Estética Dental")
        db.add_all([prof1, prof2, prof3, prof4])
        db.flush()

        camp1 = CampanhaModel(id_empresa=emp.id_empresa, titulo="Pós-Consulta WhatsApp", canal="WHATSAPP", codigo_slug="whatsapp-pos-consulta")
        camp2 = CampanhaModel(id_empresa=emp.id_empresa, titulo="Totem da Recepção", canal="TOTEM", codigo_slug="totem-recepcao")
        camp3 = CampanhaModel(id_empresa=emp.id_empresa, titulo="QR Code do Balcão", canal="QRCODE", codigo_slug="qrcode-balcao")
        db.add_all([camp1, camp2, camp3])
        db.flush()

        agora = datetime.now()
        avaliacoes_iniciais = [
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof1.id_profissional, id_campanha=camp1.id_campanha, nome_cliente="Lucas Almeida", telefone_cliente="(11) 98765-4321", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=6)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof4.id_profissional, id_campanha=camp3.id_campanha, nome_cliente="Mariana Vasconcelos", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=6) + timedelta(hours=2)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof2.id_profissional, id_campanha=camp2.id_campanha, nome_cliente="Beatriz Santos", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=5)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof4.id_profissional, id_campanha=camp1.id_campanha, nome_cliente="Gabriel Martins", telefone_cliente="(11) 98111-2233", nota=4, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=5) + timedelta(hours=3)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof1.id_profissional, id_campanha=camp1.id_campanha, nome_cliente="Fernanda Oliveira", telefone_cliente="(11) 99123-4567", nota=4, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=4)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof4.id_profissional, id_campanha=camp3.id_campanha, nome_cliente="Renata Teixeira", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=4) + timedelta(hours=1)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof3.id_profissional, id_campanha=camp3.id_campanha, nome_cliente="Carlos Eduardo", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=3)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof1.id_profissional, id_campanha=camp2.id_campanha, nome_cliente="Camila Ribeiro", telefone_cliente="(11) 98222-3344", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=3) + timedelta(hours=2)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof2.id_profissional, id_campanha=camp1.id_campanha, nome_cliente="Patrícia Lima", telefone_cliente="(11) 98456-7890", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=2)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof4.id_profissional, id_campanha=camp2.id_campanha, nome_cliente="André Farias", nota=4, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=2) + timedelta(hours=1)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof3.id_profissional, id_campanha=camp3.id_campanha, nome_cliente="Aline Pereira", telefone_cliente="(11) 96666-5544", nota=3, comentario_interno="Dificuldade para remarcar o retorno pelo telefone fixo da clínica.", redirecionado_google=False, status_tratativa="RESOLVIDO", data_avaliacao=agora - timedelta(days=6) + timedelta(hours=4), resolvido_em=agora - timedelta(days=5)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof2.id_profissional, id_campanha=camp2.id_campanha, nome_cliente="Rodrigo Azevedo", telefone_cliente="(11) 97111-8899", nota=3, comentario_interno="Faltou confirmação automática do horário da consulta por mensagem.", redirecionado_google=False, status_tratativa="RESOLVIDO", data_avaliacao=agora - timedelta(days=4) + timedelta(hours=2), resolvido_em=agora - timedelta(days=3)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof3.id_profissional, id_campanha=camp1.id_campanha, nome_cliente="Larissa Moura", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=2) + timedelta(hours=3)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof1.id_profissional, id_campanha=camp2.id_campanha, nome_cliente="Ricardo Nogueira", nota=4, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=1)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof4.id_profissional, id_campanha=camp1.id_campanha, nome_cliente="Juliano Braga", telefone_cliente="(11) 98333-4455", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=1) + timedelta(hours=2)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof2.id_profissional, id_campanha=camp3.id_campanha, nome_cliente="Tatiane Gomes", nota=4, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(days=1) + timedelta(hours=4)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof1.id_profissional, id_campanha=camp3.id_campanha, nome_cliente="Vitor Hugo Cunha", telefone_cliente="(11) 98555-6677", nota=5, redirecionado_google=True, status_tratativa="NAO_APLICAVEL", data_avaliacao=agora - timedelta(hours=1)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof3.id_profissional, id_campanha=camp1.id_campanha, nome_cliente="Marcos Vinícius", telefone_cliente="(11) 97654-3210", nota=2, comentario_interno="Aguardei mais de 40 minutos além do horário agendado na recepção.", redirecionado_google=False, status_tratativa="PENDENTE", data_avaliacao=agora - timedelta(hours=4)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof2.id_profissional, id_campanha=camp1.id_campanha, nome_cliente="Helena Souza", telefone_cliente="(11) 98888-1122", nota=1, comentario_interno="Não recebi o orçamento detalhado por WhatsApp após a avaliação inicial.", redirecionado_google=False, status_tratativa="PENDENTE", data_avaliacao=agora - timedelta(hours=3)),
            AvaliacaoModel(id_empresa=emp.id_empresa, id_profissional=prof1.id_profissional, id_campanha=camp2.id_campanha, nome_cliente="Thiago Barbosa", telefone_cliente="(11) 97777-3344", nota=3, comentario_interno="O atendimento clínico foi bom, mas o ar-condicionado da sala de espera estava desligado.", redirecionado_google=False, status_tratativa="PENDENTE", data_avaliacao=agora - timedelta(hours=2)),
        ]
        db.add_all(avaliacoes_iniciais)
        db.commit()
    finally:
        db.close()


criar_dados_iniciais()

app = FastAPI(
    title="API - Reputação Local (TCC)",
    description="Gestão de Prova Social, NPS e Ouvidoria Interna.",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(auth, prefix="/auth", tags=["Autenticação"])
app.include_router(empresa, prefix="/empresas", tags=["Empresas e Métricas"])
app.include_router(avaliacao, prefix="/avaliacoes", tags=["Avaliações"])
app.include_router(usuario, prefix="/usuario", tags=["Usuários"])
app.include_router(profissional, prefix="/profissional", tags=["Profissionais"])
app.include_router(campanha, prefix="/campanha", tags=["Campanhas"])


@app.get("/")
def read_root():
    return {"status": "online", "projeto": "tcc-reputacao-local"}


@app.get("/health")
def health():
    return {"status": "ok"}
