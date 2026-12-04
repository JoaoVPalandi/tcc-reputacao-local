from datetime import datetime, timedelta, timezone
from os import getenv

import bcrypt
import jwt
from fastapi import APIRouter, Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy import func
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.campanha import CampanhaModel
from app.model.empresa import EmpresaModel
from app.model.usuario import UsuarioModel
from app.schema.usuario import LoginSchema, RegistroContaSchema

auth = APIRouter()
bearer_scheme = HTTPBearer()

JWT_SECRET = getenv("JWT_SECRET", "segredo_tcc_reputacao_local_2026_seguro")
JWT_ALGORITMO = "HS256"

CAMPANHAS_PADRAO = (
    ("Pós-Consulta WhatsApp", "WHATSAPP", "whatsapp-pos-consulta"),
    ("Totem da Recepção", "TOTEM", "totem-recepcao"),
    ("QR Code do Balcão", "QRCODE", "qrcode-balcao"),
)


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


def exigir_admin(usuario_logado: UsuarioModel) -> None:
    """Garante que apenas usuários com perfil ADMIN executem operações administrativas."""
    if (usuario_logado.perfil or "").upper() != "ADMIN":
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Apenas administradores podem realizar esta operação.",
        )


def _serializar_usuario_sessao(usuario: UsuarioModel, empresa: EmpresaModel | None) -> dict:
    return {
        "id_usuario": usuario.id_usuario,
        "id_empresa": usuario.id_empresa,
        "nome": usuario.nome,
        "email": usuario.email,
        "perfil": usuario.perfil,
        "nome_fantasia_empresa": empresa.nome_fantasia if empresa else "",
    }


def _texto_obrigatorio(valor: str | None, nome_campo: str) -> str:
    limpo = (valor or "").strip()
    if not limpo:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"O campo '{nome_campo}' é obrigatório.",
        )
    return limpo


def _texto_opcional(valor: str | None) -> str | None:
    if not valor:
        return None
    limpo = valor.strip()
    return limpo if limpo else None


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
        "usuario": _serializar_usuario_sessao(usuario, empresa),
    }


@auth.post("/registrar", status_code=status.HTTP_201_CREATED)
def registrar_conta(dados: RegistroContaSchema, db: Session = Depends(get_db)):
    """Cadastra empresa, gestor ADMIN e 3 campanhas padrão em transação única."""
    nome_fantasia = _texto_obrigatorio(dados.nome_fantasia, "nome_fantasia")
    cnpj_limpo = _texto_obrigatorio(dados.cnpj, "cnpj")
    link_google = _texto_obrigatorio(dados.link_google_review, "link_google_review")
    admin_nome = _texto_obrigatorio(dados.admin_nome, "admin_nome")
    admin_email = _texto_obrigatorio(dados.admin_email, "admin_email").lower()

    if "@" not in admin_email or "." not in admin_email.split("@")[-1]:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Informe um e-mail válido para o administrador.",
        )

    if len(dados.admin_senha) < 6 or len(dados.admin_senha.strip()) < 6:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="A senha do administrador deve ter pelo menos 6 caracteres.",
        )

    if db.query(EmpresaModel).filter(EmpresaModel.cnpj == cnpj_limpo).first():
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Já existe uma empresa cadastrada com este CNPJ.",
        )

    if db.query(UsuarioModel).filter(func.lower(UsuarioModel.email) == admin_email).first():
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Já existe um usuário cadastrado com este e-mail.",
        )

    uf_limpa = _texto_opcional(dados.uf)
    if uf_limpa:
        uf_limpa = uf_limpa.upper()[:2]

    nova_empresa = EmpresaModel(
        nome_fantasia=nome_fantasia,
        cnpj=cnpj_limpo,
        link_google_review=link_google,
        cep=_texto_opcional(dados.cep),
        logradouro=_texto_opcional(dados.logradouro),
        cidade=_texto_opcional(dados.cidade),
        uf=uf_limpa,
    )
    db.add(nova_empresa)
    db.flush()

    novo_admin = UsuarioModel(
        id_empresa=nova_empresa.id_empresa,
        nome=admin_nome,
        email=admin_email,
        senha_hash=gerar_hash(dados.admin_senha),
        perfil="ADMIN",
        ativo=True,
    )
    db.add(novo_admin)

    campanhas_padrao = [
        CampanhaModel(
            id_empresa=nova_empresa.id_empresa,
            titulo=titulo,
            canal=canal,
            codigo_slug=slug,
            ativa=True,
        )
        for titulo, canal, slug in CAMPANHAS_PADRAO
    ]
    db.add_all(campanhas_padrao)

    db.commit()
    db.refresh(nova_empresa)
    db.refresh(novo_admin)

    return {
        "access_token": gerar_token(novo_admin),
        "token_type": "bearer",
        "usuario": _serializar_usuario_sessao(novo_admin, nova_empresa),
    }


@auth.get("/me")
def obter_sessao_atual(
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    """Retorna os dados do usuário autenticado e da sua empresa."""
    empresa = (
        db.query(EmpresaModel)
        .filter(EmpresaModel.id_empresa == usuario_logado.id_empresa)
        .first()
    )
    return {"usuario": _serializar_usuario_sessao(usuario_logado, empresa)}
