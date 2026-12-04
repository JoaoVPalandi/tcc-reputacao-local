from datetime import datetime
from typing import Literal, Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.avaliacao import AvaliacaoModel
from app.model.campanha import CampanhaModel
from app.model.empresa import EmpresaModel
from app.model.profissional import ProfissionalModel
from app.model.usuario import UsuarioModel
from app.route.auth import exigir_admin, obter_usuario_logado
from app.schema.avaliacao import AvaliacaoSchema

avaliacao = APIRouter()


def _limpar_texto(valor: str | None) -> str | None:
    if not valor:
        return None
    limpo = valor.strip()
    return limpo if limpo else None


@avaliacao.post("", status_code=status.HTTP_201_CREATED)
@avaliacao.post("/", status_code=status.HTTP_201_CREATED)
def criar_avaliacao(dados: AvaliacaoSchema, db: Session = Depends(get_db)):
    """
    Recebe a avaliação do cliente e aplica a regra de triagem inteligente:
      - Notas 4 e 5 (Promotores): redirecionado_google = True, status_tratativa = 'NAO_APLICAVEL'
      - Notas 1, 2 e 3 (Detratores): redirecionado_google = False, status_tratativa = 'PENDENTE'
    """
    empresa = (
        db.query(EmpresaModel)
        .filter(EmpresaModel.id_empresa == dados.id_empresa)
        .first()
    )
    if not empresa:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Empresa não encontrada.",
        )

    if dados.id_profissional is not None:
        prof = (
            db.query(ProfissionalModel)
            .filter(
                ProfissionalModel.id_profissional == dados.id_profissional,
                ProfissionalModel.id_empresa == empresa.id_empresa,
                ProfissionalModel.ativo.is_(True),
            )
            .first()
        )
        if not prof:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Profissional inválido ou não pertence a esta empresa.",
            )

    id_campanha = dados.id_campanha
    if id_campanha is not None:
        camp = (
            db.query(CampanhaModel)
            .filter(
                CampanhaModel.id_campanha == id_campanha,
                CampanhaModel.id_empresa == empresa.id_empresa,
            )
            .first()
        )
        if not camp:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Campanha inválida ou não pertence a esta empresa.",
            )
    elif dados.codigo_campanha:
        slug = _limpar_texto(dados.codigo_campanha)
        if slug:
            camp = (
                db.query(CampanhaModel)
                .filter(
                    CampanhaModel.codigo_slug == slug,
                    CampanhaModel.id_empresa == empresa.id_empresa,
                    CampanhaModel.ativa.is_(True),
                )
                .first()
            )
            if camp:
                id_campanha = camp.id_campanha

    if dados.nota >= 4:
        redirecionado_google = True
        status_tratativa = "NAO_APLICAVEL"
        link_retorno = empresa.link_google_review
        mensagem = "Obrigado pela sua avaliação! Você será direcionado para avaliar no Google."
    else:
        redirecionado_google = False
        status_tratativa = "PENDENTE"
        link_retorno = None
        mensagem = "Agradecemos pelo seu relato. Nossa gestão recebeu sua manifestação na ouvidoria interna."

    nova = AvaliacaoModel(
        id_empresa=empresa.id_empresa,
        id_profissional=dados.id_profissional,
        id_campanha=id_campanha,
        nome_cliente=_limpar_texto(dados.nome_cliente),
        telefone_cliente=_limpar_texto(dados.telefone_cliente),
        nota=dados.nota,
        comentario_interno=_limpar_texto(dados.comentario_interno),
        redirecionado_google=redirecionado_google,
        status_tratativa=status_tratativa,
    )
    db.add(nova)
    db.commit()
    db.refresh(nova)

    return {
        "id_avaliacao": nova.id_avaliacao,
        "id_empresa": nova.id_empresa,
        "nota": nova.nota,
        "redirecionado_google": nova.redirecionado_google,
        "status_tratativa": nova.status_tratativa,
        "link_google_review": link_retorno,
        "mensagem": mensagem,
        "data_avaliacao": nova.data_avaliacao,
    }


@avaliacao.get("/avaliacoes")
def listar_avaliacoes(
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    return (
        db.query(AvaliacaoModel)
        .filter(AvaliacaoModel.id_empresa == usuario_logado.id_empresa)
        .order_by(
            AvaliacaoModel.data_avaliacao.desc(),
            AvaliacaoModel.id_avaliacao.desc(),
        )
        .all()
    )


@avaliacao.get("/negativas")
def listar_avaliacoes_negativas(
    status_filtro: Literal["PENDENTE", "RESOLVIDO", "TODOS"] = Query(
        default="PENDENTE", alias="status"
    ),
    busca: Optional[str] = Query(default=None),
    id_profissional: Optional[int] = Query(default=None),
    id_campanha: Optional[int] = Query(default=None),
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    """Lista avaliações negativas (notas 1 a 3) da empresa do gestor logado com filtros."""
    consulta = (
        db.query(
            AvaliacaoModel,
            ProfissionalModel.nome.label("profissional_nome"),
            CampanhaModel.titulo.label("campanha_titulo"),
            CampanhaModel.canal.label("campanha_canal"),
        )
        .outerjoin(
            ProfissionalModel,
            AvaliacaoModel.id_profissional == ProfissionalModel.id_profissional,
        )
        .outerjoin(
            CampanhaModel,
            AvaliacaoModel.id_campanha == CampanhaModel.id_campanha,
        )
        .filter(
            AvaliacaoModel.id_empresa == usuario_logado.id_empresa,
            AvaliacaoModel.nota <= 3,
        )
    )

    if status_filtro in ("PENDENTE", "RESOLVIDO"):
        consulta = consulta.filter(AvaliacaoModel.status_tratativa == status_filtro)

    if id_profissional is not None:
        consulta = consulta.filter(AvaliacaoModel.id_profissional == id_profissional)

    if id_campanha is not None:
        consulta = consulta.filter(AvaliacaoModel.id_campanha == id_campanha)

    resultados = consulta.order_by(
        AvaliacaoModel.data_avaliacao.desc(),
        AvaliacaoModel.id_avaliacao.desc(),
    ).all()

    termo_busca = _limpar_texto(busca)
    termo_lower = termo_busca.lower() if termo_busca else None

    lista_saida = []
    for item, prof_nome, camp_titulo, camp_canal in resultados:
        if termo_lower:
            campos_texto = (
                (item.nome_cliente or "").lower(),
                (item.telefone_cliente or "").lower(),
                (item.comentario_interno or "").lower(),
            )
            if not any(termo_lower in campo for campo in campos_texto):
                continue

        lista_saida.append(
            {
                "id_avaliacao": item.id_avaliacao,
                "id_empresa": item.id_empresa,
                "id_profissional": item.id_profissional,
                "id_campanha": item.id_campanha,
                "nota": item.nota,
                "nome_cliente": item.nome_cliente,
                "telefone_cliente": item.telefone_cliente,
                "comentario_interno": item.comentario_interno,
                "status_tratativa": item.status_tratativa,
                "data_avaliacao": item.data_avaliacao,
                "resolvido_em": item.resolvido_em,
                "profissional_nome": prof_nome,
                "campanha_titulo": camp_titulo,
                "campanha_canal": camp_canal,
            }
        )

    return lista_saida


@avaliacao.patch("/{id_avaliacao}/resolver")
def resolver_avaliacao(
    id_avaliacao: int,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    """Marca uma avaliação negativa como RESOLVIDO."""
    item = (
        db.query(AvaliacaoModel)
        .filter(AvaliacaoModel.id_avaliacao == id_avaliacao)
        .first()
    )
    if not item:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Avaliação não encontrada.",
        )

    if item.id_empresa != usuario_logado.id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Esta avaliação pertence a outra empresa.",
        )

    if item.nota > 3:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Apenas avaliações negativas (notas 1 a 3) possuem tratativa.",
        )

    item.status_tratativa = "RESOLVIDO"
    item.resolvido_em = datetime.now()
    db.commit()
    db.refresh(item)

    return {
        "id_avaliacao": item.id_avaliacao,
        "status_tratativa": item.status_tratativa,
        "resolvido_em": item.resolvido_em,
    }


@avaliacao.delete("/delete/{id}")
def deletar_avaliacao(
    id: int,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    exigir_admin(usuario_logado)

    item = db.query(AvaliacaoModel).filter(AvaliacaoModel.id_avaliacao == id).first()
    if not item:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Avaliação com ID {id} não encontrada.",
        )

    if item.id_empresa != usuario_logado.id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Esta avaliação pertence a outra empresa.",
        )

    db.delete(item)
    db.commit()
    return {"mensagem": "Avaliação deletada com sucesso."}
