from os import getenv
from urllib.parse import quote_plus

from dotenv import load_dotenv
from sqlalchemy import create_engine, text
from sqlalchemy.orm import declarative_base, sessionmaker

load_dotenv()

DB_USER = getenv("DB_USER", "root")
DB_PSWD = getenv("DB_PSWD", "root")
DB_HOST = getenv("DB_HOST", "localhost")
DB_NAME = getenv("DB_NAME", "reputacao_local_db")


def criar_engine():
    """
    Tenta conectar no MySQL configurado no .env.
    Caso o MySQL Server não esteja ligado na máquina, ativa automaticamente
    um banco local SQLite (reputacao_local.db) para não travar a execução.
    """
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
        return create_engine(
            "sqlite:///./reputacao_local.db",
            connect_args={"check_same_thread": False},
        )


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
