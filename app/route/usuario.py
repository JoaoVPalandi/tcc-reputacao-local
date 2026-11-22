from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.usuario import UsuarioModel
from app.route.auth import gerar_hash
from app.schema.usuario import UsuarioSchema

usuario = APIRouter()


@usuario.post("/", status_code=status.HTTP_201_CREATED)
def criar_usuario(dados: UsuarioSchema, db: Session = Depends(get_db)):
    email_limpo = dados.email.strip().lower()
    if db.query(UsuarioModel).filter(UsuarioModel.email == email_limpo).first():
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Já existe um usuário com este e-mail.",
        )

    novo_usuario = UsuarioModel(
        id_empresa=dados.id_empresa,
        nome=dados.nome.strip(),
        email=email_limpo,
        senha_hash=gerar_hash(dados.senha),
        perfil=dados.perfil or "ADMIN",
        ativo=True,
    )
    db.add(novo_usuario)
    db.commit()
    db.refresh(novo_usuario)
    return {
        "id_usuario": novo_usuario.id_usuario,
        "id_empresa": novo_usuario.id_empresa,
        "nome": novo_usuario.nome,
        "email": novo_usuario.email,
        "perfil": novo_usuario.perfil,
    }


@usuario.get("/usuarios")
def listar_usuarios(db: Session = Depends(get_db)):
    lista = db.query(UsuarioModel).all()
    return [
        {
            "id_usuario": u.id_usuario,
            "id_empresa": u.id_empresa,
            "nome": u.nome,
            "email": u.email,
            "perfil": u.perfil,
            "ativo": u.ativo,
        }
        for u in lista
    ]


@usuario.put("/update/{id}")
def atualizar_usuario(id: int, dados: UsuarioSchema, db: Session = Depends(get_db)):
    user = db.query(UsuarioModel).filter(UsuarioModel.id_usuario == id).first()
    if not user:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Usuário com ID {id} não encontrado.",
        )

    user.id_empresa = dados.id_empresa
    user.nome = dados.nome.strip()
    user.email = dados.email.strip().lower()
    user.senha_hash = gerar_hash(dados.senha)
    if dados.perfil:
        user.perfil = dados.perfil

    db.commit()
    db.refresh(user)
    return {
        "id_usuario": user.id_usuario,
        "id_empresa": user.id_empresa,
        "nome": user.nome,
        "email": user.email,
        "perfil": user.perfil,
    }


@usuario.delete("/delete/{id}")
def deletar_usuario(id: int, db: Session = Depends(get_db)):
    user = db.query(UsuarioModel).filter(UsuarioModel.id_usuario == id).first()
    if not user:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Usuário com ID {id} não encontrado.",
        )

    db.delete(user)
    db.commit()
    return {"mensagem": "Usuário deletado com sucesso."}
