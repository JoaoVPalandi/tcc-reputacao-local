from typing import Optional
from pydantic import BaseModel


class ProfissionalSchema(BaseModel):
    id_empresa: Optional[int] = None
    nome: str
    cargo_especialidade: Optional[str] = None
    ativo: Optional[bool] = True

    class Config:
        from_attributes = True


class ProfissionalUpdateSchema(BaseModel):
    nome: Optional[str] = None
    cargo_especialidade: Optional[str] = None
    ativo: Optional[bool] = None
