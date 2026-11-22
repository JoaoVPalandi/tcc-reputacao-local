from datetime import datetime
from sqlalchemy import Column, DateTime, Integer, String
from app.database import Base


class EmpresaModel(Base):
    __tablename__ = "empresas"

    id_empresa = Column(Integer, primary_key=True, autoincrement=True)
    nome_fantasia = Column(String(150), nullable=False)
    cnpj = Column(String(18), nullable=False, unique=True)
    link_google_review = Column(String(500), nullable=False)
    cep = Column(String(9), nullable=True)
    logradouro = Column(String(200), nullable=True)
    cidade = Column(String(100), nullable=True)
    uf = Column(String(2), nullable=True)
    criado_em = Column(DateTime, default=datetime.now)
