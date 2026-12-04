from typing import Optional
from pydantic import BaseModel


class EmpresaSchema(BaseModel):
    nome_fantasia: str
    cnpj: str
    link_google_review: str
    cep: Optional[str] = None
    logradouro: Optional[str] = None
    cidade: Optional[str] = None
    uf: Optional[str] = None
    admin_nome: Optional[str] = None
    admin_email: Optional[str] = None
    admin_senha: Optional[str] = None

    class Config:
        from_attributes = True


class EmpresaUpdateSchema(BaseModel):
    nome_fantasia: Optional[str] = None
    link_google_review: Optional[str] = None
    cep: Optional[str] = None
    logradouro: Optional[str] = None
    cidade: Optional[str] = None
    uf: Optional[str] = None
