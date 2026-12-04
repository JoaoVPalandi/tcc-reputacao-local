from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import func
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.usuario import UsuarioModel
from app.route.auth import exigir_admin, gerar_hash, obter_usuario_logado
from app.schema.usuario import UsuarioSchema, UsuarioUpdateSchema

usuario = APIRouter()

PERFIS_VALIDOS = {"ADMIN", "ATENDENTE"}


def _validar_perfil(perfil: str | None) -> str:
    perfil_limpo = (perfil or "ADMIN").strip().upper()
    if perfil_limpo not in PERFIS_VALIDOS:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Perfil inválido. Utilize ADMIN ou ATENDENTE.",
        )
    return perfil_limpo


def _serializar_usuario(u: UsuarioModel) -> dict:
    return {
        "id_usuario": u.id_usuario,
        "id_empresa": u.id_empresa,
        "nome": u.nome,
        "email": u.email,
        "perfil": u.perfil,
        "ativo": u.ativo,
    }


@usuario.post("", status_code=status.HTTP_201_CREATED)
@usuario.post("/", status_code=status.HTTP_201_CREATED)
def criar_usuario(
    dados: UsuarioSchema,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    exigir_admin(usuario_logado)

    nome_limpo = dados.nome.strip()
    if not nome_limpo:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="O nome do usuário é obrigatório.",
        )

    email_limpo = dados.email.strip().lower()
    if not email_limpo or "@" not in email_limpo:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Informe um e-mail válido.",
        )

    if len(dados.senha) < 6 or len(dados.senha.strip()) < 6:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="A senha deve ter pelo menos 6 caracteres.",
        )

    if db.query(UsuarioModel).filter(func.lower(UsuarioModel.email) == email_limpo).first():
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Já existe um usuário com este e-mail.",
        )

    novo_usuario = UsuarioModel(
        id_empresa=usuario_logado.id_empresa,
        nome=nome_limpo,
        email=email_limpo,
        senha_hash=gerar_hash(dados.senha),
        perfil=_validar_perfil(dados.perfil),
        ativo=True,
    )
    db.add(novo_usuario)
    db.commit()
    db.refresh(novo_usuario)
    return _serializar_usuario(novo_usuario)


@usuario.get("/usuarios")
def listar_usuarios(
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    lista = (
        db.query(UsuarioModel)
        .filter(UsuarioModel.id_empresa == usuario_logado.id_empresa)
        .order_by(UsuarioModel.id_usuario.asc())
        .all()
    )
    return [_serializar_usuario(u) for u in lista]


@usuario.put("/update/{id}")
def atualizar_usuario(
    id: int,
    dados: UsuarioUpdateSchema,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    exigir_admin(usuario_logado)

    user = db.query(UsuarioModel).filter(UsuarioModel.id_usuario == id).first()
    if not user:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Usuário com ID {id} não encontrado.",
        )

    if user.id_empresa != usuario_logado.id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Este usuário pertence a outra empresa.",
        )

    campos = dados.model_fields_set
    if "nome" in campos and dados.nome is not None:
        nome_limpo = dados.nome.strip()
        if not nome_limpo:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="O nome do usuário não pode ficar vazio.",
            )
        user.nome = nome_limpo

    if "email" in campos and dados.email is not None:
        email_limpo = dados.email.strip().lower()
        if not email_limpo or "@" not in email_limpo:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Informe um e-mail válido.",
            )
        conflito = (
            db.query(UsuarioModel)
            .filter(
                func.lower(UsuarioModel.email) == email_limpo,
                UsuarioModel.id_usuario != user.id_usuario,
            )
            .first()
        )
        if conflito:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Já existe outro usuário cadastrado com este e-mail.",
            )
        user.email = email_limpo

    if "senha" in campos and dados.senha is not None and dados.senha != "":
        if len(dados.senha) < 6 or len(dados.senha.strip()) < 6:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="A senha deve ter pelo menos 6 caracteres.",
            )
        user.senha_hash = gerar_hash(dados.senha)

    if "perfil" in campos and dados.perfil is not None:
        user.perfil = _validar_perfil(dados.perfil)

    if "ativo" in campos and dados.ativo is not None:
        user.ativo = dados.ativo

    db.commit()
    db.refresh(user)
    return _serializar_usuario(user)


@usuario.delete("/delete/{id}")
def deletar_usuario(
    id: int,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    exigir_admin(usuario_logado)

    user = db.query(UsuarioModel).filter(UsuarioModel.id_usuario == id).first()
    if not user:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Usuário com ID {id} não encontrado.",
        )

    if user.id_empresa != usuario_logado.id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Este usuário pertence a outra empresa.",
        )

    if user.id_usuario == usuario_logado.id_usuario:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Você não pode excluir o próprio usuário autenticado.",
        )

    db.delete(user)
    db.commit()
    return {"mensagem": "Usuário deletado com sucesso."}
