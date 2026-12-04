from datetime import datetime, timedelta
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import func
from sqlalchemy.orm import Session

from app.database import get_db
from app.model.avaliacao import AvaliacaoModel
from app.model.campanha import CampanhaModel
from app.model.empresa import EmpresaModel
from app.model.profissional import ProfissionalModel
from app.model.usuario import UsuarioModel
from app.route.auth import exigir_admin, gerar_hash, obter_usuario_logado
from app.schema.empresa import EmpresaSchema, EmpresaUpdateSchema

empresa = APIRouter()


def _limpar_opcional(valor: str | None) -> str | None:
    if not valor:
        return None
    limpo = valor.strip()
    return limpo if limpo else None


@empresa.post("", status_code=status.HTTP_201_CREATED)
@empresa.post("/", status_code=status.HTTP_201_CREATED)
def criar_empresa(
    dados: EmpresaSchema,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    """Cadastra uma nova empresa e, opcionalmente, o usuário gestor inicial."""
    exigir_admin(usuario_logado)

    cnpj_limpo = dados.cnpj.strip()
    if db.query(EmpresaModel).filter(EmpresaModel.cnpj == cnpj_limpo).first():
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Já existe uma empresa cadastrada com este CNPJ.",
        )

    campos_admin = [dados.admin_nome, dados.admin_email, dados.admin_senha]
    criar_admin = any(c is not None for c in campos_admin)
    if criar_admin and not all(c is not None for c in campos_admin):
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Informe admin_nome, admin_email e admin_senha para criar o gestor.",
        )

    if criar_admin and dados.admin_email:
        email_admin = dados.admin_email.strip().lower()
        if db.query(UsuarioModel).filter(func.lower(UsuarioModel.email) == email_admin).first():
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="O e-mail informado para o administrador já está em uso.",
            )

    nova_empresa = EmpresaModel(
        nome_fantasia=dados.nome_fantasia.strip(),
        cnpj=cnpj_limpo,
        link_google_review=dados.link_google_review.strip(),
        cep=_limpar_opcional(dados.cep),
        logradouro=_limpar_opcional(dados.logradouro),
        cidade=_limpar_opcional(dados.cidade),
        uf=dados.uf.strip().upper()[:2] if _limpar_opcional(dados.uf) else None,
    )
    db.add(nova_empresa)
    db.flush()

    if criar_admin and dados.admin_nome and dados.admin_email and dados.admin_senha:
        novo_admin = UsuarioModel(
            id_empresa=nova_empresa.id_empresa,
            nome=dados.admin_nome.strip(),
            email=dados.admin_email.strip().lower(),
            senha_hash=gerar_hash(dados.admin_senha),
            perfil="ADMIN",
            ativo=True,
        )
        db.add(novo_admin)

    db.commit()
    db.refresh(nova_empresa)
    return nova_empresa


@empresa.get("/listar")
def listar_empresas(
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    return (
        db.query(EmpresaModel)
        .filter(EmpresaModel.id_empresa == usuario_logado.id_empresa)
        .all()
    )


@empresa.get("/minha")
def obter_minha_empresa(
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    emp = (
        db.query(EmpresaModel)
        .filter(EmpresaModel.id_empresa == usuario_logado.id_empresa)
        .first()
    )
    if not emp:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Empresa não encontrada.",
        )
    return emp


@empresa.put("/minha")
def atualizar_minha_empresa(
    dados: EmpresaUpdateSchema,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    exigir_admin(usuario_logado)

    emp = (
        db.query(EmpresaModel)
        .filter(EmpresaModel.id_empresa == usuario_logado.id_empresa)
        .first()
    )
    if not emp:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Empresa não encontrada.",
        )

    campos = dados.model_fields_set
    if "nome_fantasia" in campos:
        nome_limpo = (dados.nome_fantasia or "").strip()
        if not nome_limpo:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="O nome fantasia da empresa não pode ficar vazio.",
            )
        emp.nome_fantasia = nome_limpo

    if "link_google_review" in campos:
        link_limpo = (dados.link_google_review or "").strip()
        if not link_limpo:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="O link do Google Review não pode ficar vazio.",
            )
        emp.link_google_review = link_limpo

    if "cep" in campos:
        emp.cep = _limpar_opcional(dados.cep)
    if "logradouro" in campos:
        emp.logradouro = _limpar_opcional(dados.logradouro)
    if "cidade" in campos:
        emp.cidade = _limpar_opcional(dados.cidade)
    if "uf" in campos:
        uf_limpa = _limpar_opcional(dados.uf)
        emp.uf = uf_limpa.upper()[:2] if uf_limpa else None

    db.commit()
    db.refresh(emp)
    return emp


@empresa.get("/{id_empresa}/publico")
def obter_dados_publicos(
    id_empresa: int,
    campanha: Optional[str] = None,
    db: Session = Depends(get_db),
):
    """Retorna nome, link do Google Review e profissionais ativos para a tela pública."""
    emp = db.query(EmpresaModel).filter(EmpresaModel.id_empresa == id_empresa).first()
    if not emp:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Empresa não encontrada.",
        )

    profissionais = (
        db.query(ProfissionalModel)
        .filter(
            ProfissionalModel.id_empresa == id_empresa,
            ProfissionalModel.ativo.is_(True),
        )
        .order_by(ProfissionalModel.nome.asc())
        .all()
    )

    campanha_obj = None
    if campanha:
        campanha_obj = (
            db.query(CampanhaModel)
            .filter(
                CampanhaModel.id_empresa == id_empresa,
                CampanhaModel.codigo_slug == campanha.strip(),
                CampanhaModel.ativa.is_(True),
            )
            .first()
        )

    return {
        "id_empresa": emp.id_empresa,
        "nome_fantasia": emp.nome_fantasia,
        "link_google_review": emp.link_google_review,
        "profissionais": [
            {
                "id_profissional": p.id_profissional,
                "nome": p.nome,
                "cargo_especialidade": p.cargo_especialidade,
            }
            for p in profissionais
        ],
        "campanha": {
            "id_campanha": campanha_obj.id_campanha,
            "titulo": campanha_obj.titulo,
            "canal": campanha_obj.canal,
            "codigo_slug": campanha_obj.codigo_slug,
        }
        if campanha_obj
        else None,
    }


@empresa.get("/{id_empresa}/metricas")
def obter_metricas(
    id_empresa: int,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    """Calcula NPS, distribuição, desempenho por profissional/campanha e evolução de 7 dias."""
    if usuario_logado.id_empresa != id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Você só pode consultar métricas da sua própria empresa.",
        )

    emp = db.query(EmpresaModel).filter(EmpresaModel.id_empresa == id_empresa).first()
    if not emp:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Empresa não encontrada.",
        )

    avaliacoes = (
        db.query(AvaliacaoModel)
        .filter(AvaliacaoModel.id_empresa == id_empresa)
        .all()
    )
    profissionais = (
        db.query(ProfissionalModel)
        .filter(ProfissionalModel.id_empresa == id_empresa)
        .order_by(ProfissionalModel.nome.asc())
        .all()
    )
    campanhas = (
        db.query(CampanhaModel)
        .filter(CampanhaModel.id_empresa == id_empresa)
        .order_by(CampanhaModel.id_campanha.asc())
        .all()
    )

    total = len(avaliacoes)
    distribuicao = {1: 0, 2: 0, 3: 0, 4: 0, 5: 0}
    soma_notas = 0
    promotores = 0
    detratores = 0
    pendentes = 0
    resolvidas = 0

    stats_prof = {
        p.id_profissional: {
            "id_profissional": p.id_profissional,
            "nome": p.nome,
            "cargo_especialidade": p.cargo_especialidade,
            "total": 0,
            "soma": 0,
            "promotores": 0,
            "detratores": 0,
        }
        for p in profissionais
    }
    stats_camp = {
        c.id_campanha: {
            "id_campanha": c.id_campanha,
            "titulo": c.titulo,
            "canal": c.canal,
            "total": 0,
            "soma": 0,
        }
        for c in campanhas
    }

    hoje = datetime.now().date()
    dias_janela = [hoje - timedelta(days=offset) for offset in range(6, -1, -1)]
    stats_dias = {
        dia.strftime("%Y-%m-%d"): {
            "data": dia.strftime("%Y-%m-%d"),
            "label": dia.strftime("%d/%m"),
            "total": 0,
            "promotores": 0,
            "detratores": 0,
        }
        for dia in dias_janela
    }

    for av in avaliacoes:
        soma_notas += av.nota
        if av.nota in distribuicao:
            distribuicao[av.nota] += 1

        eh_promotor = av.nota >= 4
        if eh_promotor:
            promotores += 1
        else:
            detratores += 1

        if av.status_tratativa == "PENDENTE":
            pendentes += 1
        elif av.status_tratativa == "RESOLVIDO":
            resolvidas += 1

        if av.id_profissional in stats_prof:
            item_p = stats_prof[av.id_profissional]
            item_p["total"] += 1
            item_p["soma"] += av.nota
            if eh_promotor:
                item_p["promotores"] += 1
            else:
                item_p["detratores"] += 1

        if av.id_campanha in stats_camp:
            item_c = stats_camp[av.id_campanha]
            item_c["total"] += 1
            item_c["soma"] += av.nota

        if av.data_avaliacao is not None:
            chave_dia = av.data_avaliacao.strftime("%Y-%m-%d")
            if chave_dia in stats_dias:
                item_d = stats_dias[chave_dia]
                item_d["total"] += 1
                if eh_promotor:
                    item_d["promotores"] += 1
                else:
                    item_d["detratores"] += 1

    if total == 0:
        nota_media = 0.0
        pct_promotores = 0.0
        pct_detratores = 0.0
        nps = 0.0
    else:
        nota_media = round(soma_notas / total, 2)
        pct_promotores = round((promotores / total) * 100, 1)
        pct_detratores = round((detratores / total) * 100, 1)
        nps = round(pct_promotores - pct_detratores, 1)

    por_profissional = sorted(
        [
            {
                "id_profissional": p["id_profissional"],
                "nome": p["nome"],
                "cargo_especialidade": p["cargo_especialidade"],
                "total": p["total"],
                "nota_media": round(p["soma"] / p["total"], 2) if p["total"] > 0 else 0.0,
                "promotores": p["promotores"],
                "detratores": p["detratores"],
            }
            for p in stats_prof.values()
        ],
        key=lambda x: (-x["total"], -x["nota_media"], x["nome"]),
    )

    por_campanha = sorted(
        [
            {
                "id_campanha": c["id_campanha"],
                "titulo": c["titulo"],
                "canal": c["canal"],
                "total": c["total"],
                "nota_media": round(c["soma"] / c["total"], 2) if c["total"] > 0 else 0.0,
            }
            for c in stats_camp.values()
        ],
        key=lambda x: (-x["total"], x["titulo"]),
    )

    evolucao_diaria = list(stats_dias.values())

    return {
        "id_empresa": emp.id_empresa,
        "nome_fantasia": emp.nome_fantasia,
        "total_avaliacoes": total,
        "nota_media": nota_media,
        "total_promotores": promotores,
        "total_detratores": detratores,
        "percentual_promotores": pct_promotores,
        "percentual_detratores": pct_detratores,
        "nps": nps,
        "pendentes_tratativa": pendentes,
        "resolvidas_tratativa": resolvidas,
        "distribuicao_notas": {
            "nota_1": distribuicao[1],
            "nota_2": distribuicao[2],
            "nota_3": distribuicao[3],
            "nota_4": distribuicao[4],
            "nota_5": distribuicao[5],
        },
        "por_profissional": por_profissional,
        "por_campanha": por_campanha,
        "evolucao_diaria": evolucao_diaria,
    }


@empresa.delete("/delete/{id}")
def deletar_empresa(
    id: int,
    usuario_logado: UsuarioModel = Depends(obter_usuario_logado),
    db: Session = Depends(get_db),
):
    exigir_admin(usuario_logado)

    if id != usuario_logado.id_empresa:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Você só pode excluir a sua própria empresa.",
        )

    emp = db.query(EmpresaModel).filter(EmpresaModel.id_empresa == id).first()
    if not emp:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Empresa com ID {id} não encontrada.",
        )

    db.query(AvaliacaoModel).filter(AvaliacaoModel.id_empresa == id).delete(synchronize_session=False)
    db.query(CampanhaModel).filter(CampanhaModel.id_empresa == id).delete(synchronize_session=False)
    db.query(ProfissionalModel).filter(ProfissionalModel.id_empresa == id).delete(synchronize_session=False)
    db.query(UsuarioModel).filter(UsuarioModel.id_empresa == id).delete(synchronize_session=False)
    db.delete(emp)
    db.commit()
    return {"mensagem": "Empresa deletada com sucesso."}
