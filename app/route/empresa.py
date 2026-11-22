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
from app.route.auth import gerar_hash, obter_usuario_logado
from app.schema.empresa import EmpresaSchema

empresa = APIRouter()


@empresa.post("", status_code=status.HTTP_201_CREATED)
@empresa.post("/", status_code=status.HTTP_201_CREATED)
def criar_empresa(dados: EmpresaSchema, db: Session = Depends(get_db)):
    """Cadastra uma nova empresa e, opcionalmente, o usuário gestor inicial."""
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
        cep=dados.cep.strip() if dados.cep else None,
        logradouro=dados.logradouro.strip() if dados.logradouro else None,
        cidade=dados.cidade.strip() if dados.cidade else None,
        uf=dados.uf.strip().upper() if dados.uf else None,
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
def listar_empresas(db: Session = Depends(get_db)):
    return db.query(EmpresaModel).all()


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
    """Calcula total, nota média, distribuição e NPS (Promotores 4-5, Detratores 1-3)."""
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

    total = len(avaliacoes)
    distribuicao = {1: 0, 2: 0, 3: 0, 4: 0, 5: 0}
    soma_notas = 0
    promotores = 0
    detratores = 0
    pendentes = 0
    resolvidas = 0

    for av in avaliacoes:
        soma_notas += av.nota
        if av.nota in distribuicao:
            distribuicao[av.nota] += 1

        if av.nota >= 4:
            promotores += 1
        else:
            detratores += 1

        if av.status_tratativa == "PENDENTE":
            pendentes += 1
        elif av.status_tratativa == "RESOLVIDO":
            resolvidas += 1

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
    }


@empresa.delete("/delete/{id}")
def deletar_empresa(id: int, db: Session = Depends(get_db)):
    emp = db.query(EmpresaModel).filter(EmpresaModel.id_empresa == id).first()
    if not emp:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Empresa com ID {id} não encontrada.",
        )
    db.delete(emp)
    db.commit()
    return {"mensagem": "Empresa deletada com sucesso."}
