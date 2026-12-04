"""
Suíte de Testes Unitários e de Integração (100% SQLite temporário isolado).

Execução:
    python executar_testes_unitarios.py
    ou
    .\\.venv\\Scripts\\python.exe executar_testes_unitarios.py
"""

import os
import sqlite3
import tempfile
import unittest
from pathlib import Path

import jwt
from fastapi.testclient import TestClient
from pydantic import ValidationError
from sqlalchemy import text

# Configura banco temporário isolado ANTES de importar app.database / app.main
_TMP_DIR = tempfile.TemporaryDirectory(prefix="tcc_reputacao_tests_", ignore_cleanup_errors=True)
_DB_TEMP_PATH = Path(_TMP_DIR.name) / "test_reputacao.db"
os.environ["DB_PATH"] = str(_DB_TEMP_PATH)

from app.database import SessionLocal, engine  # noqa: E402
from app.main import app  # noqa: E402
from app.model.usuario import UsuarioModel  # noqa: E402
from app.route.auth import JWT_ALGORITMO, JWT_SECRET, gerar_hash, gerar_token, verificar_senha  # noqa: E402
from app.route.avaliacao import _limpar_texto  # noqa: E402
from app.schema.avaliacao import AvaliacaoSchema  # noqa: E402


class TestReputacaoLocalBackend(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.client = TestClient(app)

        # Login na conta demo seedada (Empresa 1 - Sorriso Pleno)
        resp_demo = cls.client.post(
            "/auth/login",
            json={"email": "admin@sorrisopleno.com.br", "senha": "admin123"},
        )
        assert resp_demo.status_code == 200, resp_demo.text
        dados_demo = resp_demo.json()
        cls.token_a = dados_demo["access_token"]
        cls.empresa_a_id = dados_demo["usuario"]["id_empresa"]
        cls.headers_a = {"Authorization": f"Bearer {cls.token_a}"}

    @classmethod
    def tearDownClass(cls) -> None:
        engine.dispose()
        _TMP_DIR.cleanup()

    def test_00_sqlite_pragmas_e_scripts_sql(self) -> None:
        """Verifica PRAGMA foreign_keys=ON, journal_mode=WAL e execução limpa de schema.sql/seed.sql."""
        with engine.connect() as conn:
            fk = conn.execute(text("PRAGMA foreign_keys")).scalar()
            jm = conn.execute(text("PRAGMA journal_mode")).scalar()
        self.assertEqual(fk, 1)
        self.assertEqual(str(jm).lower(), "wal")

        conn_sql = sqlite3.connect(":memory:")
        try:
            conn_sql.executescript(Path("database/schema.sql").read_text(encoding="utf-8"))
            conn_sql.executescript(Path("database/seed.sql").read_text(encoding="utf-8"))
            total, media = conn_sql.execute(
                "SELECT COUNT(*), ROUND(AVG(nota), 2) FROM avaliacoes"
            ).fetchone()
            self.assertEqual(total, 20)
            self.assertEqual(media, 4.1)
        finally:
            conn_sql.close()

    def test_tu01_bcrypt_e_jwt_8h(self) -> None:
        """TU-01: Valida gerar_hash, verificar_senha e expiração JWT de 8 horas."""
        senha = "MinhaSenha@2026"
        hash_gerado = gerar_hash(senha)
        self.assertTrue(hash_gerado.startswith("$2"))
        self.assertNotEqual(hash_gerado, senha)
        self.assertTrue(verificar_senha(senha, hash_gerado))
        self.assertFalse(verificar_senha("senha_errada", hash_gerado))
        self.assertTrue(verificar_senha("texto_legado", "texto_legado"))

        usuario_fake = UsuarioModel(
            id_usuario=99,
            id_empresa=7,
            nome="Teste JWT",
            email="jwt@teste.com",
            senha_hash=hash_gerado,
            perfil="ADMIN",
        )
        token = gerar_token(usuario_fake)
        payload = jwt.decode(token, JWT_SECRET, algorithms=[JWT_ALGORITMO])
        self.assertEqual(payload["sub"], "99")
        self.assertEqual(payload["id_empresa"], 7)
        self.assertEqual(payload["perfil"], "ADMIN")
        self.assertEqual(payload["exp"] - payload["iat"], 8 * 3600)

    def test_tu02_triagem_inteligente_promotor_vs_detrator(self) -> None:
        """TU-02: Notas 4-5 redirecionam ao Google; notas 1-3 abrem ouvidoria PENDENTE."""
        # Cria empresa isolada para não alterar o seed da empresa 1 usado no TU-04
        reg = self.client.post(
            "/auth/registrar",
            json={
                "nome_fantasia": "Clínica Triagem TU02",
                "cnpj": "22.222.222/0001-22",
                "link_google_review": "https://g.page/r/triagem-tu02/review",
                "admin_nome": "Gestor Triagem",
                "admin_email": "triagem@tu02.com.br",
                "admin_senha": "senha123",
            },
        )
        self.assertEqual(reg.status_code, 201, reg.text)
        emp_id = reg.json()["usuario"]["id_empresa"]
        headers_emp = {"Authorization": f"Bearer {reg.json()['access_token']}"}

        # Promotor (nota 5)
        r_prom = self.client.post(
            "/avaliacoes",
            json={
                "id_empresa": emp_id,
                "nota": 5,
                "nome_cliente": "  Cliente Promotor  ",
                "codigo_campanha": "whatsapp-pos-consulta",
            },
        )
        self.assertEqual(r_prom.status_code, 201, r_prom.text)
        d_prom = r_prom.json()
        self.assertTrue(d_prom["redirecionado_google"])
        self.assertEqual(d_prom["status_tratativa"], "NAO_APLICAVEL")
        self.assertEqual(d_prom["link_google_review"], "https://g.page/r/triagem-tu02/review")

        # Detrator (nota 2)
        r_det = self.client.post(
            "/avaliacoes",
            json={
                "id_empresa": emp_id,
                "nota": 2,
                "nome_cliente": "Cliente Detrator",
                "telefone_cliente": "(11) 99999-0000",
                "comentario_interno": "Demora no atendimento",
            },
        )
        self.assertEqual(r_det.status_code, 201, r_det.text)
        d_det = r_det.json()
        self.assertFalse(d_det["redirecionado_google"])
        self.assertEqual(d_det["status_tratativa"], "PENDENTE")
        self.assertIsNone(d_det["link_google_review"])

        # Resolver tratativa
        r_res = self.client.patch(
            f"/avaliacoes/{d_det['id_avaliacao']}/resolver",
            headers=headers_emp,
        )
        self.assertEqual(r_res.status_code, 200, r_res.text)
        self.assertEqual(r_res.json()["status_tratativa"], "RESOLVIDO")

    def test_tu03_validacao_nota_e_limpar_texto(self) -> None:
        """TU-03: Faixa 1..5 no AvaliacaoSchema e sanitização em _limpar_texto."""
        for nota_valida in (1, 2, 3, 4, 5):
            obj = AvaliacaoSchema(id_empresa=1, nota=nota_valida)
            self.assertEqual(obj.nota, nota_valida)

        for nota_invalida in (0, 6, -1):
            with self.assertRaises(ValidationError):
                AvaliacaoSchema(id_empresa=1, nota=nota_invalida)

        self.assertIsNone(_limpar_texto(None))
        self.assertIsNone(_limpar_texto(""))
        self.assertIsNone(_limpar_texto("   \t\n "))
        self.assertEqual(_limpar_texto("  olá mundo  "), "olá mundo")

    def test_tu04_metricas_seed_e_empresa_vazia(self) -> None:
        """TU-04: Métricas do seed (NPS=20.0, média=3.7), campos ricos e empresa vazia (0.0)."""
        r_seed = self.client.get(
            f"/empresas/{self.empresa_a_id}/metricas",
            headers=self.headers_a,
        )
        self.assertEqual(r_seed.status_code, 200, r_seed.text)
        m = r_seed.json()
        self.assertEqual(m["total_avaliacoes"], 20)
        self.assertEqual(m["nota_media"], 4.1)
        self.assertEqual(m["total_promotores"], 15)
        self.assertEqual(m["total_detratores"], 5)
        self.assertEqual(m["percentual_promotores"], 75.0)
        self.assertEqual(m["percentual_detratores"], 25.0)
        self.assertEqual(m["nps"], 50.0)
        self.assertEqual(m["pendentes_tratativa"], 3)
        self.assertEqual(m["resolvidas_tratativa"], 2)
        self.assertEqual(
            m["distribuicao_notas"],
            {"nota_1": 1, "nota_2": 1, "nota_3": 3, "nota_4": 5, "nota_5": 10},
        )
        self.assertEqual(len(m["por_profissional"]), 4)
        self.assertEqual(len(m["por_campanha"]), 3)
        self.assertEqual(len(m["evolucao_diaria"]), 7)
        self.assertIn("data", m["evolucao_diaria"][0])
        self.assertIn("label", m["evolucao_diaria"][0])

        # Empresa sem avaliações deve retornar 0.0 sem erro de divisão por zero
        reg_vazia = self.client.post(
            "/auth/registrar",
            json={
                "nome_fantasia": "Clínica Sem Avaliações",
                "cnpj": "33.333.333/0001-33",
                "link_google_review": "https://g.page/r/vazia/review",
                "admin_nome": "Gestor Vazia",
                "admin_email": "vazia@tu04.com.br",
                "admin_senha": "senha123",
            },
        )
        self.assertEqual(reg_vazia.status_code, 201, reg_vazia.text)
        emp_vazia_id = reg_vazia.json()["usuario"]["id_empresa"]
        headers_vazia = {"Authorization": f"Bearer {reg_vazia.json()['access_token']}"}

        r_vazia = self.client.get(f"/empresas/{emp_vazia_id}/metricas", headers=headers_vazia)
        self.assertEqual(r_vazia.status_code, 200, r_vazia.text)
        mv = r_vazia.json()
        self.assertEqual(mv["total_avaliacoes"], 0)
        self.assertEqual(mv["nota_media"], 0.0)
        self.assertEqual(mv["nps"], 0.0)
        self.assertEqual(len(mv["evolucao_diaria"]), 7)
        self.assertEqual(len(mv["por_campanha"]), 3)

    def test_tu07_registrar_conta_campanhas_padrao_e_auth_me(self) -> None:
        """TU-07: POST /auth/registrar cria empresa + ADMIN + 3 campanhas padrão e GET /auth/me funciona."""
        payload = {
            "nome_fantasia": "Odonto Vida Nova",
            "cnpj": "44.444.444/0001-44",
            "link_google_review": "https://g.page/r/odontovida/review",
            "cep": "01001-000",
            "logradouro": "Praça da Sé, 100",
            "cidade": "São Paulo",
            "uf": "sp",
            "admin_nome": "Carlos Gestor",
            "admin_email": "CARLOS@ODONTOVIDA.COM.BR",
            "admin_senha": "segredo123",
        }
        r = self.client.post("/auth/registrar", json=payload)
        self.assertEqual(r.status_code, 201, r.text)
        body = r.json()
        self.assertEqual(body["token_type"], "bearer")
        self.assertTrue(body["access_token"])
        self.assertEqual(body["usuario"]["email"], "carlos@odontovida.com.br")
        self.assertEqual(body["usuario"]["perfil"], "ADMIN")
        self.assertEqual(body["usuario"]["nome_fantasia_empresa"], "Odonto Vida Nova")

        headers_novo = {"Authorization": f"Bearer {body['access_token']}"}

        # GET /auth/me
        r_me = self.client.get("/auth/me", headers=headers_novo)
        self.assertEqual(r_me.status_code, 200, r_me.text)
        self.assertEqual(r_me.json()["usuario"]["id_empresa"], body["usuario"]["id_empresa"])
        self.assertEqual(r_me.json()["usuario"]["nome_fantasia_empresa"], "Odonto Vida Nova")

        # 3 campanhas padrão criadas
        r_camps = self.client.get("/campanha/campanhas", headers=headers_novo)
        self.assertEqual(r_camps.status_code, 200)
        slugs_canais = {(c["codigo_slug"], c["canal"]) for c in r_camps.json()}
        self.assertEqual(
            slugs_canais,
            {
                ("whatsapp-pos-consulta", "WHATSAPP"),
                ("totem-recepcao", "TOTEM"),
                ("qrcode-balcao", "QRCODE"),
            },
        )

        # Duplicidade de CNPJ -> 400
        dup_cnpj = dict(payload, admin_email="outro@odontovida.com.br")
        self.assertEqual(self.client.post("/auth/registrar", json=dup_cnpj).status_code, 400)

        # Duplicidade de e-mail -> 400
        dup_email = dict(payload, cnpj="55.555.555/0001-55")
        self.assertEqual(self.client.post("/auth/registrar", json=dup_email).status_code, 400)

        # Senha menor que 6 caracteres -> 400 ou 422
        senha_curta = dict(
            payload,
            cnpj="66.666.666/0001-66",
            admin_email="curta@odontovida.com.br",
            admin_senha="123",
        )
        self.assertIn(self.client.post("/auth/registrar", json=senha_curta).status_code, (400, 422))

    def test_tu08_bloqueio_401_403_multi_tenant_e_perfil(self) -> None:
        """TU-08: Bloqueia acesso sem token (401/403), cross-tenant (403) e não-ADMIN (403)."""
        # 1. Sem token em todas as rotas administrativas
        rotas_protegidas = [
            ("GET", "/auth/me"),
            ("GET", "/empresas/listar"),
            ("GET", "/empresas/minha"),
            ("PUT", "/empresas/minha"),
            ("DELETE", "/empresas/delete/1"),
            ("GET", "/empresas/1/metricas"),
            ("GET", "/avaliacoes/avaliacoes"),
            ("GET", "/avaliacoes/negativas"),
            ("PATCH", "/avaliacoes/7/resolver"),
            ("DELETE", "/avaliacoes/delete/7"),
            ("GET", "/profissional/profissionais"),
            ("POST", "/profissional/"),
            ("PATCH", "/profissional/1"),
            ("DELETE", "/profissional/delete/1"),
            ("GET", "/campanha/campanhas"),
            ("POST", "/campanha/"),
            ("PATCH", "/campanha/1"),
            ("DELETE", "/campanha/delete/1"),
            ("GET", "/usuario/usuarios"),
            ("POST", "/usuario/"),
            ("PUT", "/usuario/update/1"),
            ("DELETE", "/usuario/delete/1"),
        ]
        for metodo, url in rotas_protegidas:
            resp = self.client.request(metodo, url)
            self.assertIn(resp.status_code, (401, 403), f"{metodo} {url} retornou {resp.status_code}")

        # Token inválido -> 401
        r_inv = self.client.get("/auth/me", headers={"Authorization": "Bearer token_invalido"})
        self.assertEqual(r_inv.status_code, 401)

        # 2. Cria Empresa B para testar isolamento cross-tenant contra Empresa 1
        reg_b = self.client.post(
            "/auth/registrar",
            json={
                "nome_fantasia": "Empresa B Isolada",
                "cnpj": "77.777.777/0001-77",
                "link_google_review": "https://g.page/r/empresab/review",
                "admin_nome": "Admin B",
                "admin_email": "admin@empresab.com.br",
                "admin_senha": "senha123",
            },
        )
        self.assertEqual(reg_b.status_code, 201, reg_b.text)
        headers_b = {"Authorization": f"Bearer {reg_b.json()['access_token']}"}
        emp_b_id = reg_b.json()["usuario"]["id_empresa"]

        # Listagens devem retornar apenas itens da Empresa B
        self.assertEqual(len(self.client.get("/empresas/listar", headers=headers_b).json()), 1)
        self.assertEqual(self.client.get("/empresas/listar", headers=headers_b).json()[0]["id_empresa"], emp_b_id)
        self.assertEqual(self.client.get("/avaliacoes/avaliacoes", headers=headers_b).json(), [])
        self.assertEqual(self.client.get("/profissional/profissionais", headers=headers_b).json(), [])

        # Cross-tenant -> 403 em recursos da Empresa 1
        self.assertEqual(self.client.get("/empresas/1/metricas", headers=headers_b).status_code, 403)
        self.assertEqual(self.client.delete("/empresas/delete/1", headers=headers_b).status_code, 403)
        self.assertEqual(self.client.patch("/avaliacoes/7/resolver", headers=headers_b).status_code, 403)
        self.assertEqual(self.client.delete("/avaliacoes/delete/7", headers=headers_b).status_code, 403)
        self.assertEqual(self.client.patch("/profissional/1", json={"nome": "Hack"}, headers=headers_b).status_code, 403)
        self.assertEqual(self.client.delete("/profissional/delete/1", headers=headers_b).status_code, 403)
        self.assertEqual(self.client.patch("/campanha/1", json={"titulo": "Hack"}, headers=headers_b).status_code, 403)
        self.assertEqual(self.client.delete("/campanha/delete/1", headers=headers_b).status_code, 403)
        self.assertEqual(self.client.put("/usuario/update/1", json={"nome": "Hack"}, headers=headers_b).status_code, 403)
        self.assertEqual(self.client.delete("/usuario/delete/1", headers=headers_b).status_code, 403)

        # 3. Atendente da Empresa B não pode executar ações exclusivas de ADMIN -> 403
        r_atend = self.client.post(
            "/usuario/",
            json={
                "nome": "Atendente B",
                "email": "atendente@empresab.com.br",
                "senha": "senha123",
                "perfil": "ATENDENTE",
            },
            headers=headers_b,
        )
        self.assertEqual(r_atend.status_code, 201, r_atend.text)

        r_login_atend = self.client.post(
            "/auth/login",
            json={"email": "atendente@empresab.com.br", "senha": "senha123"},
        )
        headers_atend = {"Authorization": f"Bearer {r_login_atend.json()['access_token']}"}

        self.assertEqual(
            self.client.put("/empresas/minha", json={"nome_fantasia": "Alterado"}, headers=headers_atend).status_code,
            403,
        )
        self.assertEqual(self.client.delete(f"/empresas/delete/{emp_b_id}", headers=headers_atend).status_code, 403)
        self.assertEqual(
            self.client.post(
                "/usuario/",
                json={"nome": "Outro", "email": "outro@empresab.com.br", "senha": "senha123"},
                headers=headers_atend,
            ).status_code,
            403,
        )

    def test_tu09_crud_completo_e_filtros_negativas(self) -> None:
        """TU-09: CRUD de profissionais, campanhas, empresa, usuários e filtros em /avaliacoes/negativas."""
        reg = self.client.post(
            "/auth/registrar",
            json={
                "nome_fantasia": "Clínica CRUD TU09",
                "cnpj": "88.888.888/0001-88",
                "link_google_review": "https://g.page/r/crud/review",
                "admin_nome": "Admin CRUD",
                "admin_email": "admin@crudtu09.com.br",
                "admin_senha": "senha123",
            },
        )
        self.assertEqual(reg.status_code, 201, reg.text)
        emp_id = reg.json()["usuario"]["id_empresa"]
        admin_id = reg.json()["usuario"]["id_usuario"]
        headers = {"Authorization": f"Bearer {reg.json()['access_token']}"}

        # Empresa: GET/PUT /empresas/minha
        r_minha = self.client.get("/empresas/minha", headers=headers)
        self.assertEqual(r_minha.status_code, 200)
        self.assertEqual(r_minha.json()["nome_fantasia"], "Clínica CRUD TU09")

        r_upd_emp = self.client.put(
            "/empresas/minha",
            json={
                "nome_fantasia": "Clínica CRUD Atualizada",
                "link_google_review": "https://g.page/r/crud-atualizada/review",
                "cep": "01311-000",
                "logradouro": "Av. Brasil, 500",
                "cidade": "Campinas",
                "uf": "sp",
            },
            headers=headers,
        )
        self.assertEqual(r_upd_emp.status_code, 200, r_upd_emp.text)
        self.assertEqual(r_upd_emp.json()["nome_fantasia"], "Clínica CRUD Atualizada")
        self.assertEqual(r_upd_emp.json()["uf"], "SP")

        # Profissionais: POST (ignorando id_empresa diferente), GET, PATCH, DELETE
        r_prof = self.client.post(
            "/profissional/",
            json={"id_empresa": 9999, "nome": "Dr. João Silva", "cargo_especialidade": "Cardiologia"},
            headers=headers,
        )
        self.assertEqual(r_prof.status_code, 201, r_prof.text)
        prof_id = r_prof.json()["id_profissional"]
        self.assertEqual(r_prof.json()["id_empresa"], emp_id)

        r_prof2 = self.client.post(
            "/profissional/",
            json={"nome": "Dra. Ana Paula", "cargo_especialidade": "Pediatria"},
            headers=headers,
        )
        prof2_id = r_prof2.json()["id_profissional"]

        r_patch_prof = self.client.patch(
            f"/profissional/{prof_id}",
            json={"nome": "Dr. João Silva Jr.", "ativo": False},
            headers=headers,
        )
        self.assertEqual(r_patch_prof.status_code, 200)
        self.assertEqual(r_patch_prof.json()["nome"], "Dr. João Silva Jr.")
        self.assertFalse(r_patch_prof.json()["ativo"])

        # Campanhas: POST sem slug (gera slug único), POST com mesmo título (sufixo -2), PATCH, DELETE
        r_camp1 = self.client.post(
            "/campanha/",
            json={"titulo": "Pesquisa de Satisfação!", "canal": "WHATSAPP"},
            headers=headers,
        )
        self.assertEqual(r_camp1.status_code, 201, r_camp1.text)
        camp1_id = r_camp1.json()["id_campanha"]
        self.assertEqual(r_camp1.json()["codigo_slug"], "pesquisa-de-satisfacao")

        r_camp2 = self.client.post(
            "/campanha/",
            json={"titulo": "Pesquisa de Satisfação!", "canal": "QRCODE"},
            headers=headers,
        )
        self.assertEqual(r_camp2.status_code, 201, r_camp2.text)
        camp2_id = r_camp2.json()["id_campanha"]
        self.assertEqual(r_camp2.json()["codigo_slug"], "pesquisa-de-satisfacao-2")

        r_patch_camp = self.client.patch(
            f"/campanha/{camp1_id}",
            json={"titulo": "Pesquisa Atualizada", "ativa": False},
            headers=headers,
        )
        self.assertEqual(r_patch_camp.status_code, 200)
        self.assertFalse(r_patch_camp.json()["ativa"])

        # Avaliações negativas para testar filtros em GET /avaliacoes/negativas
        # Reativa prof1 para poder receber avaliação
        self.client.patch(f"/profissional/{prof_id}", json={"ativo": True}, headers=headers)
        av1 = self.client.post(
            "/avaliacoes",
            json={
                "id_empresa": emp_id,
                "id_profissional": prof_id,
                "id_campanha": camp1_id,
                "nome_cliente": "José Pereira",
                "telefone_cliente": "(19) 98888-7777",
                "nota": 2,
                "comentario_interno": "Demorou muito na recepção",
            },
        )
        self.assertEqual(av1.status_code, 201, av1.text)

        av2 = self.client.post(
            "/avaliacoes",
            json={
                "id_empresa": emp_id,
                "id_profissional": prof2_id,
                "id_campanha": camp2_id,
                "nome_cliente": "Maria Clara",
                "telefone_cliente": "(19) 91111-2222",
                "nota": 1,
                "comentario_interno": "Faltou retorno pelo WhatsApp",
            },
        )
        self.assertEqual(av2.status_code, 201, av2.text)
        av2_id = av2.json()["id_avaliacao"]
        self.client.patch(f"/avaliacoes/{av2_id}/resolver", headers=headers)

        # Filtro busca case-insensitive (incluindo acento)
        r_b1 = self.client.get("/avaliacoes/negativas?status=TODOS&busca=RECEPÇÃO", headers=headers)
        self.assertEqual(len(r_b1.json()), 1)
        self.assertEqual(r_b1.json()[0]["nome_cliente"], "José Pereira")

        r_b2 = self.client.get("/avaliacoes/negativas?status=TODOS&busca=91111-2222", headers=headers)
        self.assertEqual(len(r_b2.json()), 1)
        self.assertEqual(r_b2.json()[0]["nome_cliente"], "Maria Clara")

        # Filtro por id_profissional e id_campanha
        r_fp = self.client.get(
            f"/avaliacoes/negativas?status=TODOS&id_profissional={prof2_id}",
            headers=headers,
        )
        self.assertEqual(len(r_fp.json()), 1)
        self.assertEqual(r_fp.json()[0]["id_profissional"], prof2_id)

        r_fc = self.client.get(
            f"/avaliacoes/negativas?status=TODOS&id_campanha={camp1_id}",
            headers=headers,
        )
        self.assertEqual(len(r_fc.json()), 1)
        self.assertEqual(r_fc.json()[0]["id_campanha"], camp1_id)

        # Deletar profissional e campanha vinculados a avaliações não deve quebrar FK
        self.assertEqual(self.client.delete(f"/profissional/delete/{prof_id}", headers=headers).status_code, 200)
        self.assertEqual(self.client.delete(f"/campanha/delete/{camp1_id}", headers=headers).status_code, 200)

        # Usuários: POST, GET, PUT, DELETE (e bloqueio de auto-exclusão 400)
        r_user = self.client.post(
            "/usuario/",
            json={
                "nome": "Colaborador Novo",
                "email": "colab@crudtu09.com.br",
                "senha": "senha123",
                "perfil": "ATENDENTE",
            },
            headers=headers,
        )
        self.assertEqual(r_user.status_code, 201, r_user.text)
        colab_id = r_user.json()["id_usuario"]

        r_upd_u = self.client.put(
            f"/usuario/update/{colab_id}",
            json={"nome": "Colaborador Editado", "perfil": "ADMIN"},
            headers=headers,
        )
        self.assertEqual(r_upd_u.status_code, 200, r_upd_u.text)
        self.assertEqual(r_upd_u.json()["nome"], "Colaborador Editado")
        self.assertEqual(r_upd_u.json()["perfil"], "ADMIN")

        # Impede deletar a si mesmo -> 400
        self.assertEqual(self.client.delete(f"/usuario/delete/{admin_id}", headers=headers).status_code, 400)

        # Deleta colaborador -> 200
        self.assertEqual(self.client.delete(f"/usuario/delete/{colab_id}", headers=headers).status_code, 200)


if __name__ == "__main__":
    unittest.main(verbosity=2)
