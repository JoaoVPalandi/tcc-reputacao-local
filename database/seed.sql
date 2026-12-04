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
    (3, 1, 'Juliana Costa', 'Recepção e Atendimento', 1),
    (4, 1, 'Dr. Bruno Carvalho', 'Estética Dental', 1)
ON CONFLICT(id_profissional) DO UPDATE SET nome = excluded.nome;

INSERT INTO campanhas_coleta (
    id_campanha, id_empresa, titulo, canal, codigo_slug, ativa
) VALUES
    (1, 1, 'Pós-Consulta WhatsApp', 'WHATSAPP', 'whatsapp-pos-consulta', 1),
    (2, 1, 'Totem da Recepção', 'TOTEM', 'totem-recepcao', 1),
    (3, 1, 'QR Code do Balcão', 'QRCODE', 'qrcode-balcao', 1)
ON CONFLICT(id_campanha) DO UPDATE SET titulo = excluded.titulo;

-- 20 avaliações de exemplo distribuídas nos últimos 7 dias:
--   15 promotoras (10x nota 5, 5x nota 4) -> 75,0%
--   5 detratoras (3x nota 3, 1x nota 2, 1x nota 1) -> 25,0% (3 PENDENTE, 2 RESOLVIDO)
--   Média = 4,1 | NPS resultante = 75,0 - 25,0 = 50,0
INSERT INTO avaliacoes (
    id_avaliacao, id_empresa, id_profissional, id_campanha,
    nome_cliente, telefone_cliente, nota, comentario_interno,
    redirecionado_google, status_tratativa, data_avaliacao, resolvido_em
) VALUES
    (1, 1, 1, 1, 'Lucas Almeida', '(11) 98765-4321', 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-6 days'), NULL),
    (2, 1, 4, 3, 'Mariana Vasconcelos', NULL, 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-6 days', '+2 hours'), NULL),
    (3, 1, 2, 2, 'Beatriz Santos', NULL, 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-5 days'), NULL),
    (4, 1, 4, 1, 'Gabriel Martins', '(11) 98111-2233', 4, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-5 days', '+3 hours'), NULL),
    (5, 1, 1, 1, 'Fernanda Oliveira', '(11) 99123-4567', 4, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-4 days'), NULL),
    (6, 1, 4, 3, 'Renata Teixeira', NULL, 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-4 days', '+1 hours'), NULL),
    (7, 1, 3, 3, 'Carlos Eduardo', NULL, 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-3 days'), NULL),
    (8, 1, 1, 2, 'Camila Ribeiro', '(11) 98222-3344', 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-3 days', '+2 hours'), NULL),
    (9, 1, 2, 1, 'Patrícia Lima', '(11) 98456-7890', 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-2 days'), NULL),
    (10, 1, 4, 2, 'André Farias', NULL, 4, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-2 days', '+1 hours'), NULL),
    (11, 1, 3, 3, 'Aline Pereira', '(11) 96666-5544', 3, 'Dificuldade para remarcar o retorno pelo telefone fixo da clínica.', 0, 'RESOLVIDO', datetime('now', 'localtime', '-6 days', '+4 hours'), datetime('now', 'localtime', '-5 days')),
    (12, 1, 2, 2, 'Rodrigo Azevedo', '(11) 97111-8899', 3, 'Faltou confirmação automática do horário da consulta por mensagem.', 0, 'RESOLVIDO', datetime('now', 'localtime', '-4 days', '+2 hours'), datetime('now', 'localtime', '-3 days')),
    (13, 1, 3, 1, 'Larissa Moura', NULL, 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-2 days', '+3 hours'), NULL),
    (14, 1, 1, 2, 'Ricardo Nogueira', NULL, 4, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-1 days'), NULL),
    (15, 1, 4, 1, 'Juliano Braga', '(11) 98333-4455', 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-1 days', '+2 hours'), NULL),
    (16, 1, 2, 3, 'Tatiane Gomes', NULL, 4, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-1 days', '+4 hours'), NULL),
    (17, 1, 1, 3, 'Vitor Hugo Cunha', '(11) 98555-6677', 5, NULL, 1, 'NAO_APLICAVEL', datetime('now', 'localtime', '-1 hours'), NULL),
    (18, 1, 3, 1, 'Marcos Vinícius', '(11) 97654-3210', 2, 'Aguardei mais de 40 minutos além do horário agendado na recepção.', 0, 'PENDENTE', datetime('now', 'localtime', '-4 hours'), NULL),
    (19, 1, 2, 1, 'Helena Souza', '(11) 98888-1122', 1, 'Não recebi o orçamento detalhado por WhatsApp após a avaliação inicial.', 0, 'PENDENTE', datetime('now', 'localtime', '-3 hours'), NULL),
    (20, 1, 1, 2, 'Thiago Barbosa', '(11) 97777-3344', 3, 'O atendimento clínico foi bom, mas o ar-condicionado da sala de espera estava desligado.', 0, 'PENDENTE', datetime('now', 'localtime', '-2 hours'), NULL)
ON CONFLICT(id_avaliacao) DO UPDATE SET nota = excluded.nota;
