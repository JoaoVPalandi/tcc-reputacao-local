from os import getenv
from urllib.parse import quote_plus

from dotenv import load_dotenv
from sqlalchemy import create_engine, text
from sqlalchemy.orm import declarative_base, sessionmaker

load_dotenv()

DB_ENGINE = getenv("DB_ENGINE", "sqlite").strip().lower()
DB_USER = getenv("DB_USER", "root")
DB_PSWD = getenv("DB_PSWD", "root")
DB_HOST = getenv("DB_HOST", "localhost")
DB_NAME = getenv("DB_NAME", "reputacao_local_db")


def _criar_engine_sqlite():
    """Cria a engine do banco local SQLite (reputacao_local.db)."""
    return create_engine(
        "sqlite:///./reputacao_local.db",
        connect_args={"check_same_thread": False},
    )


def criar_engine():
    """
    Usa o banco local SQLite (reputacao_local.db) por padrão.
    Quando DB_ENGINE=mysql estiver configurado no .env, tenta conectar no MySQL
    e faz fallback automático para o SQLite local caso o servidor esteja indisponível.
    """
    if DB_ENGINE != "mysql":
        return _criar_engine_sqlite()

    usuario = quote_plus(DB_USER)
    senha = quote_plus(DB_PSWD)
    server_url = f"mysql+pymysql://{usuario}:{senha}@{DB_HOST}"
    database_url = f"{server_url}/{DB_NAME}?charset=utf8mb4"

    try:
        engine_server = create_engine(server_url, connect_args={"connect_timeout": 2})
        with engine_server.connect() as conn:
            conn.execute(
                text(
                    f"CREATE DATABASE IF NOT EXISTS `{DB_NAME}` "
                    "CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
                )
            )
            conn.commit()
        return create_engine(database_url, pool_pre_ping=True)
    except Exception as erro:
        print(f"[AVISO] MySQL indisponível ({erro}). Usando banco local SQLite (reputacao_local.db).")
        return _criar_engine_sqlite()


# Motor de conexão com o banco de dados
engine = criar_engine()

# Sessão para executar os comandos SQL
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)

# Base para os modelos das tabelas
Base = declarative_base()


# Injeção de dependência para abrir e fechar a sessão em cada rota
def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
