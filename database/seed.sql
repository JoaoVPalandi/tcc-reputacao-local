-- ============================================================================
-- Carga Inicial de Demonstração (Pré-Banca TCC)
-- Empresa: Clínica Odontológica Sorriso Pleno
-- Credenciais do gestor: admin@sorrisopleno.com.br / admin123
-- ============================================================================

USE reputacao_local_db;

INSERT INTO empresas (
    id_empresa, nome_fantasia, cnpj, link_google_review,
    cep, logradouro, cidade, uf
) VALUES (
    1,
    'Clínica Odontológica Sorriso Pleno',
    '12.345.678/0001-90',
    'https://search.google.com/local/writereview?placeid=ChIJexemploSorrisoPleno',
    '01310-100',
    'Av. Paulista, 1000',
    'São Paulo',
    'SP'
) ON DUPLICATE KEY UPDATE nome_fantasia = VALUES(nome_fantasia);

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
    TRUE
) ON DUPLICATE KEY UPDATE email = VALUES(email);

INSERT INTO profissionais (
    id_profissional, id_empresa, nome, cargo_especialidade, ativo
) VALUES
    (1, 1, 'Dra. Camila Duarte', 'Ortodontia', TRUE),
    (2, 1, 'Dr. Rafael Mendes', 'Implantodontia', TRUE),
    (3, 1, 'Juliana Costa', 'Recepção e Atendimento', TRUE)
ON DUPLICATE KEY UPDATE nome = VALUES(nome);

INSERT INTO campanhas_coleta (
    id_campanha, id_empresa, titulo, canal, codigo_slug, ativa
) VALUES
    (1, 1, 'Pós-Consulta WhatsApp', 'WHATSAPP', 'whatsapp-pos-consulta', TRUE),
    (2, 1, 'Totem da Recepção', 'TOTEM', 'totem-recepcao', TRUE),
    (3, 1, 'QR Code do Balcão', 'QRCODE', 'qrcode-balcao', TRUE)
ON DUPLICATE KEY UPDATE titulo = VALUES(titulo);

-- 10 avaliações de exemplo:
--   6 promotoras (notas 4 e 5) -> 60,0%
--   4 detratoras (notas 1, 2 e 3) -> 40,0% (3 PENDENTE, 1 RESOLVIDO)
--   NPS resultante = 60,0 - 40,0 = 20,0
INSERT INTO avaliacoes (
    id_avaliacao, id_empresa, id_profissional, id_campanha,
    nome_cliente, telefone_cliente, nota, comentario_interno,
    redirecionado_google, status_tratativa, data_avaliacao, resolvido_em
) VALUES
    (1, 1, 1, 1, 'Lucas Almeida', '(11) 98765-4321', 5, NULL, TRUE, 'NAO_APLICAVEL', DATE_SUB(NOW(), INTERVAL 6 DAY), NULL),
    (2, 1, 2, 2, 'Beatriz Santos', NULL, 5, NULL, TRUE, 'NAO_APLICAVEL', DATE_SUB(NOW(), INTERVAL 5 DAY), NULL),
    (3, 1, 1, 1, 'Fernanda Oliveira', '(11) 99123-4567', 4, NULL, TRUE, 'NAO_APLICAVEL', DATE_SUB(NOW(), INTERVAL 4 DAY), NULL),
    (4, 1, 3, 3, 'Carlos Eduardo', NULL, 5, NULL, TRUE, 'NAO_APLICAVEL', DATE_SUB(NOW(), INTERVAL 3 DAY), NULL),
    (5, 1, 2, 1, 'Patrícia Lima', '(11) 98456-7890', 5, NULL, TRUE, 'NAO_APLICAVEL', DATE_SUB(NOW(), INTERVAL 2 DAY), NULL),
    (6, 1, 1, 2, 'Ricardo Nogueira', NULL, 4, NULL, TRUE, 'NAO_APLICAVEL', DATE_SUB(NOW(), INTERVAL 1 DAY), NULL),
    (7, 1, 3, 1, 'Marcos Vinícius', '(11) 97654-3210', 2, 'Aguardei mais de 40 minutos além do horário agendado na recepção.', FALSE, 'PENDENTE', DATE_SUB(NOW(), INTERVAL 18 HOUR), NULL),
    (8, 1, 2, 1, 'Helena Souza', '(11) 98888-1122', 1, 'Não recebi o orçamento detalhado por WhatsApp após a avaliação inicial.', FALSE, 'PENDENTE', DATE_SUB(NOW(), INTERVAL 10 HOUR), NULL),
    (9, 1, 1, 2, 'Thiago Barbosa', '(11) 97777-3344', 3, 'O atendimento clínico foi bom, mas o ar-condicionado da sala de espera estava desligado.', FALSE, 'PENDENTE', DATE_SUB(NOW(), INTERVAL 3 HOUR), NULL),
    (10, 1, 3, 3, 'Aline Pereira', '(11) 96666-5544', 3, 'Dificuldade para remarcar o retorno pelo telefone fixo da clínica.', FALSE, 'RESOLVIDO', DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY))
ON DUPLICATE KEY UPDATE nota = VALUES(nota);
