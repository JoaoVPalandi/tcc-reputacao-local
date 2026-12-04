"""
Inicializador único do projeto (API FastAPI + Front-end Web).

Uso na raiz do projeto:
    python app.py
"""

import http.server
import os
import socketserver
import subprocess
import sys
import threading
from pathlib import Path

RAIZ = Path(__file__).resolve().parent
DIR_FRONTEND = RAIZ / "frontend-web"
PYTHON_VENV = RAIZ / ".venv" / "Scripts" / "python.exe"

PORTA_API = 8000
PORTA_WEB = 5500


def garantir_ambiente_virtual() -> None:
    """Usa automaticamente a pasta .venv se o Python global não tiver o uvicorn."""
    try:
        import uvicorn  # noqa: F401
    except ImportError:
        if PYTHON_VENV.exists() and Path(sys.executable).resolve() != PYTHON_VENV.resolve():
            resultado = subprocess.run(
                [str(PYTHON_VENV), str(Path(__file__).resolve()), *sys.argv[1:]]
            )
            sys.exit(resultado.returncode)
        print(
            "[ERRO] Dependências não encontradas. Execute:\n"
            "  .\\.venv\\Scripts\\pip install -r requirements.txt"
        )
        sys.exit(1)


def iniciar_frontend_web() -> None:
    """Sobe o servidor estático da pasta frontend-web na porta 5500."""

    class HandlerSilencioso(http.server.SimpleHTTPRequestHandler):
        def __init__(self, *args, **kwargs):
            super().__init__(*args, directory=str(DIR_FRONTEND), **kwargs)

        def log_message(self, format, *args):
            pass

    socketserver.TCPServer.allow_reuse_address = True
    try:
        servidor = socketserver.TCPServer(("127.0.0.1", PORTA_WEB), HandlerSilencioso)
    except OSError:
        print(f"[AVISO] Porta {PORTA_WEB} já está em uso.")
        return

    thread = threading.Thread(target=servidor.serve_forever, daemon=True)
    thread.start()


def main() -> None:
    garantir_ambiente_virtual()
    os.chdir(RAIZ)

    if os.environ.get("RUN_MAIN") != "true":
        from app.database import obter_caminho_sqlite

        caminho_sqlite = obter_caminho_sqlite()
        iniciar_frontend_web()

        print("\n" + "=" * 66)
        print("  SISTEMA DE REPUTAÇÃO LOCAL INICIADO (100% SQLite Local)")
        print("=" * 66)
        print(f"  API FastAPI    : http://127.0.0.1:{PORTA_API}")
        print(f"  Swagger (/docs): http://127.0.0.1:{PORTA_API}/docs")
        print(f"  Painel Web     : http://127.0.0.1:{PORTA_WEB}/index.html")
        print(f"  Avaliação Públ.: http://127.0.0.1:{PORTA_WEB}/avaliar.html?empresa=1")
        print(f"  Usabilidade    : http://127.0.0.1:{PORTA_WEB}/usabilidade.html")
        print(f"  Banco SQLite   : {caminho_sqlite}")
        print("  Login demo     : admin@sorrisopleno.com.br / admin123")
        print("  App Android    : abra app-android/ no Android Studio e dê Run")
        print("=" * 66 + "\n")

    import uvicorn

    uvicorn.run(
        "app.main:app",
        host="0.0.0.0",
        port=PORTA_API,
        reload=True,
        reload_dirs=[str(RAIZ / "app")],
    )


if __name__ == "__main__":
    main()
