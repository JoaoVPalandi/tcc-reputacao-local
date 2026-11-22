from datetime import datetime
from sqlalchemy import Boolean, Column, DateTime, ForeignKey, Integer, String
from app.database import Base


class CampanhaModel(Base):
    __tablename__ = "campanhas_coleta"

    id_campanha = Column(Integer, primary_key=True, autoincrement=True)
    id_empresa = Column(Integer, ForeignKey("empresas.id_empresa"), nullable=False)
    titulo = Column(String(120), nullable=False)
    canal = Column(String(20), default="LINK_WEB")
    codigo_slug = Column(String(60), nullable=False, unique=True)
    ativa = Column(Boolean, default=True)
    criado_em = Column(DateTime, default=datetime.now)
