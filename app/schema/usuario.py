from typing import Optional
from pydantic import BaseModel, Field


class UsuarioSchema(BaseModel):
    id_empresa: Optional[int] = None
    nome: str
    email: str
    senha: str = Field(..., min_length=6)
    perfil: Optional[str] = "ADMIN"

    class Config:
        from_attributes = True


class UsuarioUpdateSchema(BaseModel):
    id_empresa: Optional[int] = None
    nome: Optional[str] = None
    email: Optional[str] = None
    senha: Optional[str] = None
    perfil: Optional[str] = None
    ativo: Optional[bool] = None


class LoginSchema(BaseModel):
    email: str
    senha: str


class RegistroContaSchema(BaseModel):
    nome_fantasia: str
    cnpj: str
    link_google_review: str
    cep: Optional[str] = None
    logradouro: Optional[str] = None
    cidade: Optional[str] = None
    uf: Optional[str] = None
    admin_nome: str
    admin_email: str
    admin_senha: str = Field(..., min_length=6)
