-- ============================================================================
-- Carga Inicial de Demonstração (SQLite 3 - Pré-Banca TCC)
-- Empresa: Clínica Odontológica Sorriso Pleno
-- Credenciais do gestor: admin@sorrisopleno.com.br / admin123
-- ============================================================================

PRAGMA foreign_keys = ON;

INSERT INTO empresas (
    id_empresa, nome_fantasia, cnpj, link_google_review,
    cep, logradouro, cidade, uf
) VALUES (
    1,
    'Clínica Odontológica Sorriso Pleno',
    '12.345.678/0001-90',
    'https://www.google.com/maps',
    '01310-100',
    'Av. Paulista, 1000',
    'São Paulo',
    'SP'
) ON CONFLICT(id_empresa) DO UPDATE SET nome_fantasia = excluded.nome_fantasia;

-- Hash bcrypt gerado para a senha padrão de demonstração ("admin123")
INSERT INTO usuarios (
    id_usuario, id_empresa, nome, email, senha_hash, perfil, ativo
) VALUES (
    1,
    1,
    'Mariana Ferreira',
    'admin@sorrisopleno.com.br',
    '$2b$12$fkgxwZdZ7dltTcH0v9S9eezRAJ0yws7ia1wuxG6jFPmvtYLpoQh1W',
    'ADMIN',
    1
) ON CONFLICT(id_usuario) DO UPDATE SET email = excluded.email;

INSERT INTO profissionais (
    id_profissional, id_empresa, nome, cargo_especialidade, ativo
) VALUES
    (1, 1, 'Dra. Camila Duarte', 'Ortodontia', 1),
    (2, 1, 'Dr. Rafael Mendes', 'Implantodontia', 1),
    (3, 1, 'Juliana Costa', 'Recepção e Atendimento', 1)
ON CONFLICT(id_profissional) DO UPDATE SET nome = excluded.nome;

INSERT INTO campanhas_coleta (
    id_campanha, id_empresa, titulo, canal, codigo_slug, ativa
) VALUES
    (1, 1, 'Pós-Consulta WhatsApp', 'WHATSAPP', 'whatsapp-pos-consulta', 1),
    (2, 1, 'Totem da Recepção', 'TOTEM', 'totem-recepcao', 1),
    (3, 1, 'QR Code do Balcão', 'QRCODE', 'qrcode-balcao', 1)
ON CONFLICT(id_campanha) DO UPDATE SET titulo = excluded.titulo;

-- 10 avaliações de exemplo:
--   6 promotoras (notas 4 e 5) -> 60,0%
--   4 detratoras (notas 1, 2 e 3) -> 40,0% (3 PENDENTE, 1 RESOLVIDO)
--   Média = 3,7 | NPS resultante = 60,0 - 40,0 = 20,0
INSERT INTO avaliacoes (
    id_avaliacao, id_empresa, id_profissional, id_campanha,
    nome_cliente, telefone_cliente, nota, comentario_interno,
    redirecionado_google, status_tratativa, data_avaliacao, resolvido_em
) VALUES
    (1, 1, 1, 1, 'Lucas Almeida', '(11) 98765-4321', 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-6 days'), NULL),
    (2, 1, 2, 2, 'Beatriz Santos', NULL, 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-5 days'), NULL),
    (3, 1, 1, 1, 'Fernanda Oliveira', '(11) 99123-4567', 4, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-4 days'), NULL),
    (4, 1, 3, 3, 'Carlos Eduardo', NULL, 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-3 days'), NULL),
    (5, 1, 2, 1, 'Patrícia Lima', '(11) 98456-7890', 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-2 days'), NULL),
    (6, 1, 1, 2, 'Ricardo Nogueira', NULL, 4, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-1 days'), NULL),
    (7, 1, 3, 1, 'Marcos Vinícius', '(11) 97654-3210', 2, 'Aguardei mais de 40 minutos além do horário agendado na recepção.', 0, 'PENDENTE', datetime('now', 'localtime', '-18 hours'), NULL),
    (8, 1, 2, 1, 'Helena Souza', '(11) 98888-1122', 1, 'Não recebi o orçamento detalhado por WhatsApp após a avaliação inicial.', 0, 'PENDENTE', datetime('now', 'localtime', '-10 hours'), NULL),
    (9, 1, 1, 2, 'Thiago Barbosa', '(11) 97777-3344', 3, 'O atendimento clínico foi bom, mas o ar-condicionado da sala de espera estava desligado.', 0, 'PENDENTE', datetime('now', 'localtime', '-3 hours'), NULL),
    (10, 1, 3, 3, 'Aline Pereira', '(11) 96666-5544', 3, 'Dificuldade para remarcar o retorno pelo telefone fixo da clínica.', 0, 'RESOLVIDO', datetime('now', 'localtime', '-7 days'), datetime('now', 'localtime', '-6 days'))
ON CONFLICT(id_avaliacao) DO UPDATE SET nota = excluded.nota;
