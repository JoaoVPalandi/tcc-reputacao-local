from typing import Optional
from pydantic import BaseModel


class UsuarioSchema(BaseModel):
    id_empresa: int
    nome: str
    email: str
    senha: str
    perfil: Optional[str] = "ADMIN"

    class Config:
        from_attributes = True


class LoginSchema(BaseModel):
    email: str
    senha: str
