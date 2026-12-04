from os import getenv
from pathlib import Path

from dotenv import load_dotenv
from sqlalchemy import create_engine, event
from sqlalchemy.orm import declarative_base, sessionmaker

load_dotenv()

RAIZ = Path(__file__).resolve().parent.parent


def obter_caminho_sqlite() -> Path:
    """Retorna o caminho resolvido do arquivo SQLite configurado via DB_PATH ou padrão local."""
    db_path = getenv("DB_PATH", "").strip()
    if not db_path:
        return (RAIZ / "reputacao_local.db").resolve()
    if db_path.startswith("sqlite:///"):
        db_path = db_path.removeprefix("sqlite:///")
    caminho = Path(db_path)
    if not caminho.is_absolute():
        caminho = RAIZ / caminho
    return caminho.resolve()


def obter_url_sqlite() -> str:
    """Monta a URL SQLAlchemy exclusivamente para SQLite."""
    db_path = getenv("DB_PATH", "").strip()
    if not db_path:
        return "sqlite:///./reputacao_local.db"
    if db_path == ":memory:":
        return "sqlite:///:memory:"
    if db_path.startswith("sqlite:///"):
        return db_path
    return f"sqlite:///{obter_caminho_sqlite().as_posix()}"


SQLALCHEMY_DATABASE_URL = obter_url_sqlite()

# Motor de conexão local exclusivo SQLite
engine = create_engine(
    SQLALCHEMY_DATABASE_URL,
    connect_args={"check_same_thread": False},
)


@event.listens_for(engine, "connect")
def _habilitar_pragmas_sqlite(dbapi_connection, connection_record) -> None:
    """Garante integridade referencial e modo WAL em toda conexão SQLite."""
    cursor = dbapi_connection.cursor()
    cursor.execute("PRAGMA foreign_keys=ON")
    cursor.execute("PRAGMA journal_mode=WAL")
    cursor.close()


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
