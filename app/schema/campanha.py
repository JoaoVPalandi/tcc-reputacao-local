from typing import Optional
from pydantic import BaseModel


class CampanhaSchema(BaseModel):
    id_empresa: int
    titulo: str
    canal: Optional[str] = "LINK_WEB"
    codigo_slug: str
    ativa: Optional[bool] = True

    class Config:
        from_attributes = True
