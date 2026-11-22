from datetime import datetime, timedelta, timezone
from os import getenv

import bcrypt
import jwt
from fastapi import APIRouter, Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy import func
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.empresa import EmpresaModel
from app.model.usuario import UsuarioModel
from app.schema.usuario import LoginSchema

auth = APIRouter()
bearer_scheme = HTTPBearer()

JWT_SECRET = getenv("JWT_SECRET", "segredo_tcc_reputacao_local_2026_seguro")
JWT_ALGORITMO = "HS256"


def gerar_hash(senha: str) -> str:
    """Gera um hash bcrypt seguro para armazenar a senha no banco."""
    return bcrypt.hashpw(senha.encode("utf-8"), bcrypt.gensalt()).decode("utf-8")


def verificar_senha(senha_digitada: str, senha_salva: str) -> bool:
    """Valida senha bcrypt (ou texto simples caso cadastrada direto no banco)."""
    if senha_salva.startswith("$2"):
        try:
            return bcrypt.checkpw(senha_digitada.encode("utf-8"), senha_salva.encode("utf-8"))
        except ValueError:
            return False
    return senha_digitada == senha_salva


def gerar_token(usuario: UsuarioModel) -> str:
    """Cria token JWT válido por 8 horas contendo os dados essenciais do usuário."""
    agora = datetime.now(timezone.utc)
    payload = {
        "sub": str(usuario.id_usuario),
        "id_empresa": usuario.id_empresa,
        "perfil": usuario.perfil,
        "iat": agora,
        "exp": agora + timedelta(hours=8),
    }
    return jwt.encode(payload, JWT_SECRET, algorithm=JWT_ALGORITMO)


def obter_usuario_logado(
    credentials: HTTPAuthorizationCredentials = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> UsuarioModel:
    """Valida o token Bearer enviado no cabeçalho Authorization."""
    try:
        payload = jwt.decode(credentials.credentials, JWT_SECRET, algorithms=[JWT_ALGORITMO])
        id_usuario = int(payload["sub"])
    except Exception:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token de autenticação inválido ou expirado.",
        )

    usuario = db.query(UsuarioModel).filter(UsuarioModel.id_usuario == id_usuario).first()
    if not usuario or not usuario.ativo:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Usuário não encontrado ou inativo.",
        )
    return usuario


@auth.post("/login")
def login(dados: LoginSchema, db: Session = Depends(get_db)):
    """Autentica o gestor/atendente e devolve o token JWT e os dados da empresa."""
    email_limpo = dados.email.strip().lower()
    usuario = (
        db.query(UsuarioModel)
        .filter(func.lower(UsuarioModel.email) == email_limpo)
        .first()
    )

    if not usuario or not usuario.ativo or not verificar_senha(dados.senha, usuario.senha_hash):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="E-mail ou senha inválidos.",
        )

    empresa = (
        db.query(EmpresaModel)
        .filter(EmpresaModel.id_empresa == usuario.id_empresa)
        .first()
    )

    return {
        "access_token": gerar_token(usuario),
        "token_type": "bearer",
        "usuario": {
            "id_usuario": usuario.id_usuario,
            "id_empresa": usuario.id_empresa,
            "nome": usuario.nome,
            "email": usuario.email,
            "perfil": usuario.perfil,
            "nome_fantasia_empresa": empresa.nome_fantasia if empresa else "",
        },
    }
