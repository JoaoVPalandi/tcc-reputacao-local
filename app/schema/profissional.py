from typing import Optional
from pydantic import BaseModel


class ProfissionalSchema(BaseModel):
    id_empresa: int
    nome: str
    cargo_especialidade: Optional[str] = None
    ativo: Optional[bool] = True

    class Config:
        from_attributes = True
