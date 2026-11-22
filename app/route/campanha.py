from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.campanha import CampanhaModel
from app.schema.campanha import CampanhaSchema

campanha = APIRouter()


@campanha.post("/", status_code=status.HTTP_201_CREATED)
def criar_campanha(dados: CampanhaSchema, db: Session = Depends(get_db)):
    nova = CampanhaModel(**dados.model_dump())
    db.add(nova)
    db.commit()
    db.refresh(nova)
    return nova


@campanha.get("/campanhas")
def listar_campanhas(db: Session = Depends(get_db)):
    return db.query(CampanhaModel).all()


@campanha.delete("/delete/{id}")
def deletar_campanha(id: int, db: Session = Depends(get_db)):
    item = db.query(CampanhaModel).filter(CampanhaModel.id_campanha == id).first()
    if not item:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Campanha com ID {id} não encontrada.",
        )

    db.delete(item)
    db.commit()
    return {"mensagem": "Campanha deletada com sucesso."}
