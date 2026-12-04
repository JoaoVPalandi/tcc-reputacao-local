from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.avaliacao import AvaliacaoModel
from app.model.profissional import ProfissionalModel
from app.model.usuario import UsuarioModel
from app.route.auth import obter_usuario_logado
from app.schema.profissional import ProfissionalSchema, ProfissionalUpdateSchema

profissional = APIRouter()


def _limpar_opcional(valor: str | None) -> str | None:
    if not valor:
        return None
    limpo = valor.strip()
    return limpo if limpo else None


@profissional.post("", status_code=status.HTTP_201_CREATED)
@profissional.post("/", status_code=status.HTTP_201_CREATED)
def criar_profissional(
    dados: ProfissionalSchema,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    nome_limpo = dados.nome.strip()
    if not nome_limpo:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="O nome do profissional é obrigatório.",
        )

    novo = ProfissionalModel(
        id_empresa=usuario_logado.id_empresa,
        nome=nome_limpo,
        cargo_especialidade=_limpar_opcional(dados.cargo_especialidade),
        ativo=True if dados.ativo is None else dados.ativo,
    )
    db.add(novo)
    db.commit()
    db.refresh(novo)
    return novo


@profissional.get("/profissionais")
def listar_profissionais(
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    return (
        db.query(ProfissionalModel)
        .filter(ProfissionalModel.id_empresa == usuario_logado.id_empresa)
        .order_by(ProfissionalModel.nome.asc())
        .all()
    )


@profissional.patch("/{id}")
def atualizar_profissional(
    id: int,
    dados: ProfissionalUpdateSchema,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    item = (
        db.query(ProfissionalModel)
        .filter(ProfissionalModel.id_profissional == id)
        .first()
    )
    if not item:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Profissional com ID {id} não encontrado.",
        )

    if item.id_empresa != usuario_logado.id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Este profissional pertence a outra empresa.",
        )

    campos = dados.model_fields_set
    if "nome" in campos:
        nome_limpo = (dados.nome or "").strip()
        if not nome_limpo:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="O nome do profissional não pode ficar vazio.",
            )
        item.nome = nome_limpo

    if "cargo_especialidade" in campos:
        item.cargo_especialidade = _limpar_opcional(dados.cargo_especialidade)

    if "ativo" in campos and dados.ativo is not None:
        item.ativo = dados.ativo

    db.commit()
    db.refresh(item)
    return item


@profissional.delete("/delete/{id}")
def deletar_profissional(
    id: int,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    item = (
        db.query(ProfissionalModel)
        .filter(ProfissionalModel.id_profissional == id)
        .first()
    )
    if not item:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Profissional com ID {id} não encontrado.",
        )

    if item.id_empresa != usuario_logado.id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Este profissional pertence a outra empresa.",
        )

    db.query(AvaliacaoModel).filter(
        AvaliacaoModel.id_profissional == item.id_profissional
    ).update({AvaliacaoModel.id_profissional: None}, synchronize_session=False)

    db.delete(item)
    db.commit()
    return {"mensagem": "Profissional deletado com sucesso."}
