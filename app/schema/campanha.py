from typing import Optional
from pydantic import BaseModel


class CampanhaSchema(BaseModel):
    id_empresa: Optional[int] = None
    titulo: str
    canal: Optional[str] = "LINK_WEB"
    codigo_slug: Optional[str] = None
    ativa: Optional[bool] = True

    class Config:
        from_attributes = True


class CampanhaUpdateSchema(BaseModel):
    titulo: Optional[str] = None
    canal: Optional[str] = None
    ativa: Optional[bool] = None
