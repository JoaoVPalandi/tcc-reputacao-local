from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.profissional import ProfissionalModel
from app.schema.profissional import ProfissionalSchema

profissional = APIRouter()


@profissional.post("/", status_code=status.HTTP_201_CREATED)
def criar_profissional(dados: ProfissionalSchema, db: Session = Depends(get_db)):
    novo = ProfissionalModel(**dados.model_dump())
    db.add(novo)
    db.commit()
    db.refresh(novo)
    return novo


@profissional.get("/profissionais")
def listar_profissionais(db: Session = Depends(get_db)):
    return db.query(ProfissionalModel).all()


@profissional.delete("/delete/{id}")
def deletar_profissional(id: int, db: Session = Depends(get_db)):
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

    db.delete(item)
    db.commit()
    return {"mensagem": "Profissional deletado com sucesso."}
