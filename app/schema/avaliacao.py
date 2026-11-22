from typing import Optional
from pydantic import BaseModel, Field


class AvaliacaoSchema(BaseModel):
    id_empresa: int
    nota: int = Field(..., ge=1, le=5)
    nome_cliente: Optional[str] = None
    telefone_cliente: Optional[str] = None
    comentario_interno: Optional[str] = None
    id_profissional: Optional[int] = None
    id_campanha: Optional[int] = None
    codigo_campanha: Optional[str] = None

    class Config:
        from_attributes = True
