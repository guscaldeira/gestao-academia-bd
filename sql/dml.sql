-- =====================================================================
-- SISTEMA DE GESTAO DE ACADEMIA - DML (dados de teste) - PostgreSQL
-- Banco de Dados I
--
-- COMO EXECUTAR: rode DEPOIS do 01_ddl.sql, no banco "academia".
--
-- Este script pode ser executado varias vezes: ele limpa as tabelas
-- (TRUNCATE ... RESTART IDENTITY) e insere tudo de novo, com os IDs
-- sempre comecando em 1.
--
-- DATAS RELATIVAS: as datas de matriculas, fichas, check-ins e pagamentos
-- sao calculadas a partir da data de hoje (CURRENT_DATE). Assim, a
-- matricula "ativa" e a ficha "vigente" continuam validas no dia da
-- apresentacao, e as consultas do mes sempre trazem resultado.
--
-- CENARIOS COBERTOS (para demonstrar todas as historias):
--   * plano inativo (Promocional) que nao aparece na lista de planos ativos
--   * aluno inativo (Diego), atendente inativo (Rafael) e instrutor inativo (Bruno)
--   * matriculas em meses diferentes, com NOVA e RENOVACAO
--   * aluno com historico de varios planos (Joao: 1 nova + 2 renovacoes)
--   * matricula vencida (Felipe, Diego) e matricula cancelada (Carla)
--   * ficha vigente e ficha antiga (vencida) do mesmo aluno (Joao)
--   * mensalidade pendente no mes atual (Marcos)
--   * aula lotada (Pilates: 2 vagas, 2 inscritos)
--   * alunos sem check-in (Carla, Diego)
--
-- Mapa de IDs (ordem de insercao):
--   alunos: 1 Joao, 2 Ana, 3 Marcos, 4 Beatriz, 5 Felipe, 6 Carla, 7 Diego
--   atendentes: 1 Carlos, 2 Mariana, 3 Rafael (inativo)
--   instrutores: 1 Pedro, 2 Lucas, 3 Camila, 4 Bruno (inativo)
--   planos: 1 Basico, 2 Premium, 3 Trimestral, 4 Anual, 5 Promocional (inativo)
-- =====================================================================

SET client_encoding = 'UTF8';

BEGIN;

-- ---------------------------------------------------------------------
-- LIMPEZA (permite rodar o script mais de uma vez)
-- ---------------------------------------------------------------------
TRUNCATE TABLE inscricao_aula, item_ficha, pagamento, checkin, matricula,
               ficha_treino, aula, exercicio, modalidade, instrutor,
               plano, aluno, atendente
RESTART IDENTITY CASCADE;

-- ---------------------------------------------------------------------
-- DATAS DE REFERENCIA (tabela temporaria, existe so durante a execucao)
--   m0 = 1o dia do mes atual     m1 = 1o dia do mes passado
--   m2 = 1o dia de 2 meses atras m3 = 1o dia de 3 meses atras
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS ref;
CREATE TEMP TABLE ref AS
SELECT date_trunc('month', CURRENT_DATE)::date                       AS m0,
       (date_trunc('month', CURRENT_DATE) - INTERVAL '1 month')::date AS m1,
       (date_trunc('month', CURRENT_DATE) - INTERVAL '2 month')::date AS m2,
       (date_trunc('month', CURRENT_DATE) - INTERVAL '3 month')::date AS m3;


-- ---------------------------------------------------------------------
-- ATENDENTES
-- ---------------------------------------------------------------------
INSERT INTO atendente (nome, cpf, telefone, turno, ativo) VALUES
('Carlos Silva',  '111.111.111-11', '71999990001', 'Manhã', TRUE),
('Mariana Souza', '222.222.222-22', '71999990002', 'Tarde', TRUE),
('Rafael Costa',  '123.123.123-12', '71999990003', 'Noite', FALSE);

-- ---------------------------------------------------------------------
-- ALUNOS
-- ---------------------------------------------------------------------
INSERT INTO aluno (nome, cpf, data_nascimento, telefone, email, endereco, ativo) VALUES
('João Santos',    '333.333.333-33', '2000-05-10', '71988880001', 'joao@email.com',    'Salvador - BA',      TRUE),
('Ana Oliveira',   '444.444.444-44', '1998-08-20', '71988880002', 'ana@email.com',     'Salvador - BA',      TRUE),
('Marcos Pereira', '777.777.777-77', '1995-03-15', '71988880003', 'marcos@email.com',  'Lauro de Freitas - BA', TRUE),
('Beatriz Lima',   '888.888.888-88', '2001-11-02', '71988880004', 'beatriz@email.com', 'Salvador - BA',      TRUE),
('Felipe Nunes',   '999.999.999-99', '1999-07-25', '71988880005', 'felipe@email.com',  'Camaçari - BA',      TRUE),
('Carla Mendes',   '101.010.101-01', '1997-01-30', '71988880006', 'carla@email.com',   'Salvador - BA',      TRUE),
('Diego Teixeira', '121.212.121-21', '1994-09-12', '71988880007', 'diego@email.com',   'Salvador - BA',      FALSE);

-- ---------------------------------------------------------------------
-- PLANOS
-- ---------------------------------------------------------------------
INSERT INTO plano (nome, descricao, valor_mensal, duracao_meses, ativo) VALUES
('Básico',       'Acesso à musculação',                     99.90,  1,  TRUE),
('Premium',      'Musculação e aulas coletivas',           149.90,  1,  TRUE),
('Trimestral',   'Premium com 3 meses de duração',         129.90,  3,  TRUE),
('Anual',        'Musculação e aulas por 12 meses',        109.90, 12,  TRUE),
('Promocional',  'Plano de lançamento (encerrado)',         79.90,  1,  FALSE);

-- ---------------------------------------------------------------------
-- INSTRUTORES
-- ---------------------------------------------------------------------
INSERT INTO instrutor (nome, cpf, telefone, cref, especialidade, ativo) VALUES
('Pedro Almeida',  '555.555.555-55', '71977770001', 'CREF12345', 'Musculação',          TRUE),
('Lucas Ferreira', '666.666.666-66', '71977770002', 'CREF67890', 'Funcional',           TRUE),
('Camila Rocha',   '131.313.131-31', '71977770003', 'CREF24680', 'Spinning e Pilates',  TRUE),
('Bruno Lima',     '141.414.141-41', '71977770004', 'CREF13579', 'Zumba',               FALSE);

-- ---------------------------------------------------------------------
-- MODALIDADES
-- ---------------------------------------------------------------------
INSERT INTO modalidade (nome) VALUES
('Musculação'),   -- 1
('Funcional'),    -- 2
('Spinning'),     -- 3
('Pilates'),      -- 4
('Zumba');        -- 5

-- ---------------------------------------------------------------------
-- EXERCICIOS
-- ---------------------------------------------------------------------
INSERT INTO exercicio (nome, grupo_muscular) VALUES
('Supino reto',      'Peitoral'),   -- 1
('Agachamento',      'Pernas'),     -- 2
('Rosca direta',     'Bíceps'),     -- 3
('Puxada frontal',   'Costas'),     -- 4
('Leg press',        'Pernas'),     -- 5
('Desenvolvimento',  'Ombros'),     -- 6
('Tríceps corda',    'Tríceps'),    -- 7
('Abdominal supra',  'Abdômen');    -- 8

-- ---------------------------------------------------------------------
-- MATRICULAS (id_aluno, id_plano, registro, inicio, fim, cancelamento, tipo)
-- Planos de 1 mes: o fim e o ultimo dia do mes do inicio.
-- ---------------------------------------------------------------------
INSERT INTO matricula
    (id_aluno, id_plano, data_registro, data_inicio, data_fim, data_cancelamento, tipo)
-- 1: Joao, Premium, nova (2 meses atras)
SELECT 1, 2, r.m2, r.m2, r.m1 - 1, NULL::date, 'NOVA'      FROM ref r
UNION ALL
-- 2: Joao, Premium, renovacao (mes passado)
SELECT 1, 2, r.m1, r.m1, r.m0 - 1, NULL::date, 'RENOVACAO' FROM ref r
UNION ALL
-- 3: Joao, Premium, renovacao (mes atual) -> matricula ativa
SELECT 1, 2, r.m0, r.m0, (r.m0 + INTERVAL '1 month')::date - 1, NULL::date, 'RENOVACAO' FROM ref r
UNION ALL
-- 4: Ana, Basico, nova (mes atual) -> ativa
SELECT 2, 1, r.m0, r.m0, (r.m0 + INTERVAL '1 month')::date - 1, NULL::date, 'NOVA' FROM ref r
UNION ALL
-- 5: Marcos, Trimestral, nova (mes passado, dura 3 meses) -> ativa
SELECT 3, 3, r.m1, r.m1, (r.m1 + INTERVAL '3 month')::date - 1, NULL::date, 'NOVA' FROM ref r
UNION ALL
-- 6: Beatriz, Anual, nova (2 meses atras, dura 12 meses) -> ativa
SELECT 4, 4, r.m2, r.m2, (r.m2 + INTERVAL '12 month')::date - 1, NULL::date, 'NOVA' FROM ref r
UNION ALL
-- 7: Felipe, Basico, nova (2 meses atras) -> vencida, nao renovou
SELECT 5, 1, r.m2, r.m2, r.m1 - 1, NULL::date, 'NOVA' FROM ref r
UNION ALL
-- 8: Carla, Premium, nova (mes atual) -> CANCELADA hoje
SELECT 6, 2, r.m0, r.m0, (r.m0 + INTERVAL '1 month')::date - 1, CURRENT_DATE, 'NOVA' FROM ref r
UNION ALL
-- 9: Diego (aluno inativo), Basico, nova (3 meses atras) -> vencida
SELECT 7, 1, r.m3, r.m3, r.m2 - 1, NULL::date, 'NOVA' FROM ref r;

-- ---------------------------------------------------------------------
-- PAGAMENTOS (id_matricula, valor, data, forma, mes de referencia)
-- ---------------------------------------------------------------------
INSERT INTO pagamento
    (id_matricula, valor, data_pagamento, forma_pagamento, mes_referencia)
SELECT 1, 149.90, r.m2, 'PIX',            to_char(r.m2, 'YYYY-MM') FROM ref r   -- Joao, 2 meses atras
UNION ALL
SELECT 2, 149.90, r.m1, 'PIX',            to_char(r.m1, 'YYYY-MM') FROM ref r   -- Joao, mes passado
UNION ALL
SELECT 3, 149.90, r.m0, 'PIX',            to_char(r.m0, 'YYYY-MM') FROM ref r   -- Joao, mes atual
UNION ALL
SELECT 4,  99.90, r.m0, 'CARTAO_CREDITO', to_char(r.m0, 'YYYY-MM') FROM ref r   -- Ana, mes atual
UNION ALL
SELECT 5, 129.90, r.m1, 'BOLETO',         to_char(r.m1, 'YYYY-MM') FROM ref r   -- Marcos, mes passado (mes atual PENDENTE)
UNION ALL
SELECT 6, 109.90, r.m2, 'CARTAO_DEBITO',  to_char(r.m2, 'YYYY-MM') FROM ref r   -- Beatriz, 2 meses atras
UNION ALL
SELECT 6, 109.90, r.m1, 'CARTAO_DEBITO',  to_char(r.m1, 'YYYY-MM') FROM ref r   -- Beatriz, mes passado
UNION ALL
SELECT 6, 109.90, r.m0, 'CARTAO_DEBITO',  to_char(r.m0, 'YYYY-MM') FROM ref r   -- Beatriz, mes atual
UNION ALL
SELECT 7,  99.90, r.m2, 'DINHEIRO',       to_char(r.m2, 'YYYY-MM') FROM ref r   -- Felipe
UNION ALL
SELECT 8, 149.90, r.m0, 'PIX',            to_char(r.m0, 'YYYY-MM') FROM ref r   -- Carla (pagou e depois cancelou)
UNION ALL
SELECT 9,  99.90, r.m3, 'DINHEIRO',       to_char(r.m3, 'YYYY-MM') FROM ref r;  -- Diego

-- ---------------------------------------------------------------------
-- CHECK-INS (id_aluno, id_atendente, data e hora)
-- So alunos que tinham matricula ativa na data do check-in.
-- ---------------------------------------------------------------------
INSERT INTO checkin (id_aluno, id_atendente, data_hora) VALUES
(1, 1, (CURRENT_DATE - 1) + TIME '08:00'),   -- Joao
(1, 1, (CURRENT_DATE - 3) + TIME '08:15'),
(1, 2, (CURRENT_DATE - 5) + TIME '18:30'),
(3, 1, (CURRENT_DATE - 2) + TIME '07:50'),   -- Marcos
(4, 1, (CURRENT_DATE - 1) + TIME '06:45'),   -- Beatriz
(4, 2, (CURRENT_DATE - 2) + TIME '19:00'),
(4, 2, (CURRENT_DATE - 6) + TIME '19:05');

-- Ana: check-ins depois do inicio da matricula dela (1o dia do mes atual)
INSERT INTO checkin (id_aluno, id_atendente, data_hora)
SELECT 2, 2, GREATEST(CURRENT_DATE - 1, r.m0) + TIME '09:00' FROM ref r
UNION ALL
SELECT 2, 2, GREATEST(CURRENT_DATE - 4, r.m0) + TIME '09:10' FROM ref r;

-- Felipe: check-in antigo, na epoca da matricula dele, registrado pelo
-- atendente que hoje esta inativo (Rafael)
INSERT INTO checkin (id_aluno, id_atendente, data_hora)
SELECT 5, 3, (r.m2 + 3) + TIME '10:00' FROM ref r;

-- ---------------------------------------------------------------------
-- FICHAS DE TREINO (id_aluno, id_instrutor, inicio, validade)
-- ---------------------------------------------------------------------
INSERT INTO ficha_treino (id_aluno, id_instrutor, data_inicio, data_validade) VALUES
(1, 1, CURRENT_DATE - 90, CURRENT_DATE - 16),   -- 1: Joao, ficha ANTIGA (vencida)
(1, 1, CURRENT_DATE - 15, CURRENT_DATE + 45),   -- 2: Joao, ficha VIGENTE
(2, 2, CURRENT_DATE - 10, CURRENT_DATE + 50),   -- 3: Ana, vigente
(3, 1, CURRENT_DATE - 20, CURRENT_DATE + 40),   -- 4: Marcos, vigente
(4, 1, CURRENT_DATE - 5,  CURRENT_DATE + 55);   -- 5: Beatriz, vigente

-- ---------------------------------------------------------------------
-- ITENS DAS FICHAS (id_ficha, id_exercicio, series, repeticoes, carga_kg)
-- ---------------------------------------------------------------------
INSERT INTO item_ficha (id_ficha, id_exercicio, series, repeticoes, carga_kg) VALUES
-- ficha 1 (Joao, antiga)
(1, 1, 3, 12, 15.00),
(1, 2, 3, 12, 30.00),
-- ficha 2 (Joao, vigente)
(2, 1, 4, 10, 25.00),
(2, 2, 4, 10, 40.00),
(2, 3, 3, 12, 12.00),
(2, 7, 3, 12, 20.00),
-- ficha 3 (Ana)
(3, 5, 3, 15, 60.00),
(3, 4, 3, 12, 25.00),
(3, 6, 3, 12, 15.00),
-- ficha 4 (Marcos)
(4, 1, 3, 12, 30.00),
(4, 4, 3, 10, 35.00),
(4, 5, 4, 12, 80.00),
-- ficha 5 (Beatriz) - abdominal sem carga (peso do corpo)
(5, 2, 4, 12, 35.00),
(5, 6, 3, 12, 12.00),
(5, 3, 3, 12, 10.00),
(5, 8, 3, 20, NULL);

-- ---------------------------------------------------------------------
-- AULAS (id_modalidade, id_instrutor, dia, horario, capacidade)
-- ---------------------------------------------------------------------
INSERT INTO aula (id_modalidade, id_instrutor, dia_semana, horario, capacidade) VALUES
(2, 2, 'SEGUNDA', '08:00', 20),   -- 1: Funcional com Lucas
(3, 3, 'QUARTA',  '10:00', 15),   -- 2: Spinning com Camila
(4, 3, 'SEXTA',   '09:00',  2),   -- 3: Pilates com Camila (so 2 vagas)
(1, 1, 'TERCA',   '19:00', 12),   -- 4: Musculacao orientada com Pedro
(2, 2, 'QUINTA',  '18:30', 20);   -- 5: Funcional com Lucas

-- ---------------------------------------------------------------------
-- INSCRICOES EM AULAS (id_aluno, id_aula) - so alunos com matricula ativa
-- ---------------------------------------------------------------------
INSERT INTO inscricao_aula (id_aluno, id_aula) VALUES
(1, 1), (2, 1), (3, 1),   -- Funcional segunda: 3 de 20
(1, 2), (4, 2),           -- Spinning quarta: 2 de 15
(2, 3), (4, 3),           -- Pilates sexta: 2 de 2 (LOTADA)
(3, 5);                   -- Funcional quinta: 1 de 20

COMMIT;