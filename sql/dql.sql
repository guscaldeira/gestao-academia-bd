-- =====================================================================
-- SISTEMA DE GESTAO DE ACADEMIA - DQL (consultas) - PostgreSQL
-- Banco de Dados I
--
-- COMO EXECUTAR: rode DEPOIS do 01_ddl.sql e do 02_dml.sql, no banco
-- "academia". Cada consulta e independente: selecione uma e execute
-- (no pgAdmin: selecione o trecho e aperte F5) para mostrar na apresentacao.
--
-- PARAMETROS: onde aparece "-- troque ..." basta alterar o valor.
--   id do aluno de exemplo: 1 (Joao Santos)
--
-- SITUACAO DA MATRICULA (nao e uma coluna, e calculada):
--   cancelada -> data_cancelamento preenchida
--   ativa     -> hoje entre data_inicio e data_fim
--   vencida   -> data_fim ja passou
--
-- INDICE
--   1. Planos ativos                                        (HU10)
--   2. Check-ins registrados                                (HU16, HU17)
--   3. Alunos, atendentes e instrutores cadastrados         (HU02, HU07)
--   4. Ficha de treino vigente (exercicios, series, carga)  (HU26)
--   5. Historico de planos contratados e pagamentos         (HU29)
--   6. Matriculas e renovacoes do mes                       (HU13)
--   7. Mensalidades pendentes do mes                        (HU28)
--   8. Grade de aulas e alunos inscritos                    (HU20, HU22)
--
-- ACOMPANHAMENTO COMPLETO DO ALUNO (HU30): a tela reune as consultas
-- 4 (ficha vigente), 5.1 e 5.2 (planos e pagamentos) e 2.2 (presencas),
-- todas filtradas pelo mesmo id do aluno.
-- =====================================================================


-- =====================================================================
-- 1. PLANOS ATIVOS
-- =====================================================================
SELECT id_plano,
       nome,
       descricao,
       valor_mensal,
       duracao_meses
FROM plano
WHERE ativo = TRUE
ORDER BY valor_mensal;


-- =====================================================================
-- 2. CHECK-INS REGISTRADOS
-- =====================================================================

-- 2.1 Todos os check-ins (mais recentes primeiro)
SELECT c.id_checkin,
       a.nome                            AS aluno,
       to_char(c.data_hora, 'DD/MM/YYYY') AS data,
       to_char(c.data_hora, 'HH24:MI')    AS hora,
       at.nome                           AS atendente
FROM checkin c
JOIN aluno     a  ON a.id_aluno     = c.id_aluno
JOIN atendente at ON at.id_atendente = c.id_atendente
ORDER BY c.data_hora DESC;

-- 2.2 Check-ins de um aluno (frequencia do aluno)
SELECT to_char(c.data_hora, 'DD/MM/YYYY') AS data,
       to_char(c.data_hora, 'HH24:MI')    AS hora,
       at.nome                           AS atendente
FROM checkin c
JOIN atendente at ON at.id_atendente = c.id_atendente
WHERE c.id_aluno = 1   -- trocar pelo id do aluno
ORDER BY c.data_hora DESC;

-- 2.3 Check-ins de uma data (aqui: ontem)
SELECT a.nome                            AS aluno,
       to_char(c.data_hora, 'HH24:MI')    AS hora,
       at.nome                           AS atendente
FROM checkin c
JOIN aluno     a  ON a.id_aluno     = c.id_aluno
JOIN atendente at ON at.id_atendente = c.id_atendente
WHERE c.data_hora::date = CURRENT_DATE - 1   -- trocar pela data, ex.: DATE '2026-11-27'
ORDER BY c.data_hora;


-- =====================================================================
-- 3. ALUNOS, ATENDENTES E INSTRUTORES
-- =====================================================================

-- 3.1 Alunos cadastrados, com a situacao da matricula
SELECT a.id_aluno,
       a.nome,
       a.cpf,
       a.telefone,
       CASE WHEN a.ativo THEN 'Ativo' ELSE 'Inativo' END AS cadastro,
       CASE
           WHEN EXISTS (SELECT 1
                        FROM matricula m
                        WHERE m.id_aluno = a.id_aluno
                          AND m.data_cancelamento IS NULL
                          AND CURRENT_DATE BETWEEN m.data_inicio AND m.data_fim)
           THEN 'Matricula ativa'
           ELSE 'Sem matricula ativa'
       END AS situacao_matricula
FROM aluno a
ORDER BY a.nome;

-- 3.2 Atendentes / recepcao
SELECT id_atendente,
       nome,
       cpf,
       telefone,
       turno,
       CASE WHEN ativo THEN 'Ativo' ELSE 'Inativo' END AS situacao
FROM atendente
ORDER BY nome;

-- 3.3 Instrutores
SELECT id_instrutor,
       nome,
       cpf,
       telefone,
       cref,
       especialidade,
       CASE WHEN ativo THEN 'Ativo' ELSE 'Inativo' END AS situacao
FROM instrutor
ORDER BY nome;


-- =====================================================================
-- 4. FICHA DE TREINO VIGENTE (exercicios, series, repeticoes e carga)
--    Vigente = hoje entre data_inicio e data_validade.
-- =====================================================================
SELECT a.nome                AS aluno,
       i.nome                AS instrutor,
       f.data_inicio,
       f.data_validade,
       e.nome                AS exercicio,
       e.grupo_muscular,
       it.series,
       it.repeticoes,
       it.carga_kg
FROM ficha_treino f
JOIN aluno      a  ON a.id_aluno     = f.id_aluno
JOIN instrutor  i  ON i.id_instrutor = f.id_instrutor
JOIN item_ficha it ON it.id_ficha    = f.id_ficha
JOIN exercicio  e  ON e.id_exercicio = it.id_exercicio
WHERE f.id_aluno = 1   -- trocar pelo id do aluno
  AND CURRENT_DATE BETWEEN f.data_inicio AND f.data_validade
ORDER BY it.id_item_ficha;


-- =====================================================================
-- 5. HISTORICO DE PLANOS CONTRATADOS E PAGAMENTOS DE UM ALUNO
-- =====================================================================

-- 5.1 Planos contratados (matriculas e renovacoes)
SELECT m.id_matricula,
       p.nome        AS plano,
       m.tipo,
       m.data_inicio,
       m.data_fim,
       p.valor_mensal,
       CASE
           WHEN m.data_cancelamento IS NOT NULL THEN 'Cancelada'
           WHEN CURRENT_DATE BETWEEN m.data_inicio AND m.data_fim THEN 'Ativa'
           WHEN m.data_fim < CURRENT_DATE THEN 'Vencida'
           ELSE 'Futura'
       END AS situacao
FROM matricula m
JOIN plano p ON p.id_plano = m.id_plano
WHERE m.id_aluno = 1   -- trocar pelo id do aluno
ORDER BY m.data_inicio DESC;

-- 5.2 Pagamentos / mensalidades pagas
SELECT pg.mes_referencia,
       pg.data_pagamento,
       pg.valor,
       pg.forma_pagamento,
       p.nome AS plano
FROM pagamento pg
JOIN matricula m ON m.id_matricula = pg.id_matricula
JOIN plano     p ON p.id_plano     = m.id_plano
WHERE m.id_aluno = 1   -- trocar pelo id do aluno
ORDER BY pg.mes_referencia DESC;

-- 5.3 Total pago pelo aluno
SELECT a.nome        AS aluno,
       COUNT(pg.id_pagamento) AS mensalidades_pagas,
       COALESCE(SUM(pg.valor), 0) AS total_pago
FROM aluno a
LEFT JOIN matricula m  ON m.id_aluno     = a.id_aluno
LEFT JOIN pagamento pg ON pg.id_matricula = m.id_matricula
WHERE a.id_aluno = 1   -- trocar pelo id do aluno
GROUP BY a.nome;


-- =====================================================================
-- 6. MATRICULAS E RENOVACOES DO MES
--    O mes considerado e o da data de registro da matricula.
-- =====================================================================

-- 6.1 Lista (aqui: mes atual)
SELECT m.id_matricula,
       a.nome       AS aluno,
       p.nome       AS plano,
       m.tipo,
       m.data_registro,
       m.data_inicio,
       m.data_fim
FROM matricula m
JOIN aluno a ON a.id_aluno = m.id_aluno
JOIN plano p ON p.id_plano = m.id_plano
WHERE to_char(m.data_registro, 'YYYY-MM') = to_char(CURRENT_DATE, 'YYYY-MM')   -- trocar por um mes, ex.: '2026-11'
ORDER BY m.data_registro, a.nome;

-- 6.2 Resumo do mes: quantas novas e quantas renovacoes
SELECT m.tipo,
       COUNT(*) AS quantidade
FROM matricula m
WHERE to_char(m.data_registro, 'YYYY-MM') = to_char(CURRENT_DATE, 'YYYY-MM')   -- trocar por um mes, ex.: '2026-11'
GROUP BY m.tipo
ORDER BY m.tipo;


-- =====================================================================
-- 7. MENSALIDADES PENDENTES DO MES
--    Alunos com matricula ativa que ainda nao pagaram o mes.
-- =====================================================================
SELECT a.nome         AS aluno,
       p.nome         AS plano,
       p.valor_mensal AS valor_devido
FROM matricula m
JOIN aluno a ON a.id_aluno = m.id_aluno
JOIN plano p ON p.id_plano = m.id_plano
WHERE m.data_cancelamento IS NULL
  AND CURRENT_DATE BETWEEN m.data_inicio AND m.data_fim
  AND NOT EXISTS (SELECT 1
                  FROM pagamento pg
                  WHERE pg.id_matricula   = m.id_matricula
                    AND pg.mes_referencia = to_char(CURRENT_DATE, 'YYYY-MM'))   -- trocar por um mes, ex.: '2026-11'
ORDER BY a.nome;


-- =====================================================================
-- 8. GRADE DE AULAS E ALUNOS INSCRITOS
-- =====================================================================

-- 8.1 Grade de aulas (ordenada por dia da semana e horario), com vagas livres
SELECT au.id_aula,
       mo.nome        AS modalidade,
       i.nome         AS instrutor,
       au.dia_semana,
       au.horario,
       au.capacidade,
       COUNT(ia.id_inscricao)                 AS inscritos,
       au.capacidade - COUNT(ia.id_inscricao) AS vagas_livres
FROM aula au
JOIN modalidade mo ON mo.id_modalidade = au.id_modalidade
JOIN instrutor  i  ON i.id_instrutor   = au.id_instrutor
LEFT JOIN inscricao_aula ia ON ia.id_aula = au.id_aula
GROUP BY au.id_aula, mo.nome, i.nome, au.dia_semana, au.horario, au.capacidade
ORDER BY array_position(ARRAY['SEGUNDA','TERCA','QUARTA','QUINTA','SEXTA','SABADO','DOMINGO'],
                        au.dia_semana::text),
         au.horario;

-- 8.2 Alunos inscritos em uma aula
SELECT a.nome AS aluno,
       a.telefone
FROM inscricao_aula ia
JOIN aluno a ON a.id_aluno = ia.id_aluno
WHERE ia.id_aula = 1   -- trocar pelo id da aula
ORDER BY a.nome;