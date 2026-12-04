from datetime import datetime
from sqlalchemy import Boolean, Column, DateTime, ForeignKey, Integer, String, Text
from app.database import Base


class AvaliacaoModel(Base):
    __tablename__ = "avaliacoes"

    id_avaliacao = Column(Integer, primary_key=True, autoincrement=True)
    id_empresa = Column(Integer, ForeignKey("empresas.id_empresa", ondelete="CASCADE"), nullable=False)
    id_profissional = Column(Integer, ForeignKey("profissionais.id_profissional", ondelete="SET NULL"), nullable=True)
    id_campanha = Column(Integer, ForeignKey("campanhas_coleta.id_campanha", ondelete="SET NULL"), nullable=True)
    nome_cliente = Column(String(100), nullable=True)
    telefone_cliente = Column(String(20), nullable=True)
    nota = Column(Integer, nullable=False)
    comentario_interno = Column(Text, nullable=True)
    redirecionado_google = Column(Boolean, default=False)
    status_tratativa = Column(String(20), default="NAO_APLICAVEL")
    data_avaliacao = Column(DateTime, default=datetime.now)
    resolvido_em = Column(DateTime, nullable=True)
