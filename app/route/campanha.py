import re
import unicodedata

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.avaliacao import AvaliacaoModel
from app.model.campanha import CampanhaModel
from app.model.usuario import UsuarioModel
from app.route.auth import obter_usuario_logado
from app.schema.campanha import CampanhaSchema, CampanhaUpdateSchema

campanha = APIRouter()

CANAIS_VALIDOS = {"WHATSAPP", "TOTEM", "QRCODE", "LINK_WEB"}


def _normalizar_slug(texto: str) -> str:
    sem_acentos = (
        unicodedata.normalize("NFKD", texto)
        .encode("ascii", "ignore")
        .decode("ascii")
    )
    slug = re.sub(r"[^a-z0-9]+", "-", sem_acentos.lower()).strip("-")
    return (slug or "campanha")[:45].strip("-") or "campanha"


def _gerar_slug_unico(db: Session, id_empresa: int, titulo: str) -> str:
    base = _normalizar_slug(titulo)
    candidato = base
    sufixo = 2
    while (
        db.query(CampanhaModel)
        .filter(
            CampanhaModel.id_empresa == id_empresa,
            CampanhaModel.codigo_slug == candidato,
        )
        .first()
    ):
        candidato = f"{base[:40]}-{sufixo}"
        sufixo += 1
    return candidato


def _validar_canal(canal: str | None) -> str:
    canal_limpo = (canal or "LINK_WEB").strip().upper()
    if canal_limpo not in CANAIS_VALIDOS:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Canal inválido. Utilize WHATSAPP, TOTEM, QRCODE ou LINK_WEB.",
        )
    return canal_limpo


@campanha.post("", status_code=status.HTTP_201_CREATED)
@campanha.post("/", status_code=status.HTTP_201_CREATED)
def criar_campanha(
    dados: CampanhaSchema,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    titulo_limpo = dados.titulo.strip()
    if not titulo_limpo:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="O título da campanha é obrigatório.",
        )

    canal_limpo = _validar_canal(dados.canal)
    slug_informado = (dados.codigo_slug or "").strip()

    if slug_informado:
        slug_final = _normalizar_slug(slug_informado)
        existente = (
            db.query(CampanhaModel)
            .filter(
                CampanhaModel.id_empresa == usuario_logado.id_empresa,
                CampanhaModel.codigo_slug == slug_final,
            )
            .first()
        )
        if existente:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Já existe uma campanha com este código nesta empresa.",
            )
    else:
        slug_final = _gerar_slug_unico(db, usuario_logado.id_empresa, titulo_limpo)

    nova = CampanhaModel(
        id_empresa=usuario_logado.id_empresa,
        titulo=titulo_limpo,
        canal=canal_limpo,
        codigo_slug=slug_final,
        ativa=True if dados.ativa is None else dados.ativa,
    )
    db.add(nova)
    db.commit()
    db.refresh(nova)
    return nova


@campanha.get("/campanhas")
def listar_campanhas(
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    return (
        db.query(CampanhaModel)
        .filter(CampanhaModel.id_empresa == usuario_logado.id_empresa)
        .order_by(CampanhaModel.id_campanha.asc())
        .all()
    )


@campanha.patch("/{id}")
def atualizar_campanha(
    id: int,
    dados: CampanhaUpdateSchema,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    item = db.query(CampanhaModel).filter(CampanhaModel.id_campanha == id).first()
    if not item:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Campanha com ID {id} não encontrada.",
        )

    if item.id_empresa != usuario_logado.id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Esta campanha pertence a outra empresa.",
        )

    campos = dados.model_fields_set
    if "titulo" in campos:
        titulo_limpo = (dados.titulo or "").strip()
        if not titulo_limpo:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="O título da campanha não pode ficar vazio.",
            )
        item.titulo = titulo_limpo

    if "canal" in campos and dados.canal is not None:
        item.canal = _validar_canal(dados.canal)

    if "ativa" in campos and dados.ativa is not None:
        item.ativa = dados.ativa

    db.commit()
    db.refresh(item)
    return item


@campanha.delete("/delete/{id}")
def deletar_campanha(
    id: int,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    item = db.query(CampanhaModel).filter(CampanhaModel.id_campanha == id).first()
    if not item:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Campanha com ID {id} não encontrada.",
        )

    if item.id_empresa != usuario_logado.id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Esta campanha pertence a outra empresa.",
        )

    db.query(AvaliacaoModel).filter(
        AvaliacaoModel.id_campanha == item.id_campanha
    ).update({AvaliacaoModel.id_campanha: None}, synchronize_session=False)

    db.delete(item)
    db.commit()
    return {"mensagem": "Campanha deletada com sucesso."}
