-- =====================================================================
-- SISTEMA DE GESTAO DE ACADEMIA - DDL (PostgreSQL)
-- Banco de Dados I
--
-- COMO EXECUTAR:
--   1. Crie o banco antes (pelo pgAdmin ou pelo terminal):
--        CREATE DATABASE academia;
--   2. Conecte-se ao banco "academia".
--   3. Execute este script inteiro.
--
-- O script pode ser executado mais de uma vez: ele apaga as tabelas
-- existentes (DROP ... IF EXISTS) antes de recria-las.
--
-- Valores aceitos nos campos de texto controlado (CHECK):
--   matricula.tipo              : 'NOVA', 'RENOVACAO'
--   aula.dia_semana             : 'SEGUNDA', 'TERCA', 'QUARTA', 'QUINTA',
--                                 'SEXTA', 'SABADO', 'DOMINGO'
--   pagamento.forma_pagamento   : 'PIX', 'CARTAO_CREDITO', 'CARTAO_DEBITO',
--                                 'DINHEIRO', 'BOLETO'
--   pagamento.mes_referencia    : formato 'AAAA-MM' (exemplo: '2026-11')
-- =====================================================================


-- ---------------------------------------------------------------------
-- LIMPEZA (ordem inversa das dependencias)
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS inscricao_aula CASCADE;
DROP TABLE IF EXISTS item_ficha     CASCADE;
DROP TABLE IF EXISTS pagamento      CASCADE;
DROP TABLE IF EXISTS checkin        CASCADE;
DROP TABLE IF EXISTS matricula      CASCADE;
DROP TABLE IF EXISTS ficha_treino   CASCADE;
DROP TABLE IF EXISTS aula           CASCADE;
DROP TABLE IF EXISTS exercicio      CASCADE;
DROP TABLE IF EXISTS modalidade     CASCADE;
DROP TABLE IF EXISTS instrutor      CASCADE;
DROP TABLE IF EXISTS plano          CASCADE;
DROP TABLE IF EXISTS aluno          CASCADE;
DROP TABLE IF EXISTS atendente      CASCADE;


-- ---------------------------------------------------------------------
-- 1. ATENDENTE
-- ---------------------------------------------------------------------
CREATE TABLE atendente (
    id_atendente  INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome          VARCHAR(100) NOT NULL,
    cpf           VARCHAR(14)  NOT NULL UNIQUE,
    telefone      VARCHAR(20),
    turno         VARCHAR(30),
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE
);

-- ---------------------------------------------------------------------
-- 2. ALUNO
-- ---------------------------------------------------------------------
CREATE TABLE aluno (
    id_aluno         INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome             VARCHAR(100) NOT NULL,
    cpf              VARCHAR(14)  NOT NULL UNIQUE,
    data_nascimento  DATE,
    telefone         VARCHAR(20),
    email            VARCHAR(100),
    endereco         VARCHAR(200),
    ativo            BOOLEAN      NOT NULL DEFAULT TRUE
);

-- ---------------------------------------------------------------------
-- 3. PLANO
-- ---------------------------------------------------------------------
CREATE TABLE plano (
    id_plano       INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome           VARCHAR(100)  NOT NULL,
    descricao      TEXT,
    valor_mensal   DECIMAL(10,2) NOT NULL,
    duracao_meses  INT           NOT NULL,
    ativo          BOOLEAN       NOT NULL DEFAULT TRUE,

    CONSTRAINT ck_plano_valor   CHECK (valor_mensal > 0),
    CONSTRAINT ck_plano_duracao CHECK (duracao_meses > 0)
);

-- ---------------------------------------------------------------------
-- 4. INSTRUTOR
-- ---------------------------------------------------------------------
CREATE TABLE instrutor (
    id_instrutor   INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome           VARCHAR(100) NOT NULL,
    cpf            VARCHAR(14)  NOT NULL UNIQUE,
    telefone       VARCHAR(20),
    cref           VARCHAR(30)  NOT NULL UNIQUE,
    especialidade  VARCHAR(100),
    ativo          BOOLEAN      NOT NULL DEFAULT TRUE
);

-- ---------------------------------------------------------------------
-- 5. MODALIDADE
-- ---------------------------------------------------------------------
CREATE TABLE modalidade (
    id_modalidade  INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome           VARCHAR(100) NOT NULL UNIQUE
);

-- ---------------------------------------------------------------------
-- 6. EXERCICIO
-- ---------------------------------------------------------------------
CREATE TABLE exercicio (
    id_exercicio    INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome            VARCHAR(100) NOT NULL UNIQUE,
    grupo_muscular  VARCHAR(100)
);

-- ---------------------------------------------------------------------
-- 7. CHECKIN
-- ---------------------------------------------------------------------
CREATE TABLE checkin (
    id_checkin    INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_aluno      INT       NOT NULL,
    id_atendente  INT       NOT NULL,
    data_hora     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_checkin_aluno
        FOREIGN KEY (id_aluno)     REFERENCES aluno(id_aluno),
    CONSTRAINT fk_checkin_atendente
        FOREIGN KEY (id_atendente) REFERENCES atendente(id_atendente)
);

-- ---------------------------------------------------------------------
-- 8. MATRICULA
--    A situacao (ativa, vencida, cancelada) NAO e armazenada: ela e
--    calculada a partir de data_fim e data_cancelamento (3FN).
-- ---------------------------------------------------------------------
CREATE TABLE matricula (
    id_matricula       INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_aluno           INT         NOT NULL,
    id_plano           INT         NOT NULL,
    data_registro      DATE        NOT NULL DEFAULT CURRENT_DATE,
    data_inicio        DATE        NOT NULL,
    data_fim           DATE        NOT NULL,
    data_cancelamento  DATE,
    tipo               VARCHAR(20) NOT NULL,

    CONSTRAINT fk_matricula_aluno
        FOREIGN KEY (id_aluno) REFERENCES aluno(id_aluno),
    CONSTRAINT fk_matricula_plano
        FOREIGN KEY (id_plano) REFERENCES plano(id_plano),

    CONSTRAINT ck_matricula_tipo
        CHECK (tipo IN ('NOVA', 'RENOVACAO')),
    CONSTRAINT ck_matricula_periodo
        CHECK (data_fim >= data_inicio),
    CONSTRAINT ck_matricula_cancelamento
        CHECK (data_cancelamento IS NULL OR data_cancelamento >= data_inicio)
);

-- ---------------------------------------------------------------------
-- 9. PAGAMENTO
-- ---------------------------------------------------------------------
CREATE TABLE pagamento (
    id_pagamento     INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_matricula     INT           NOT NULL,
    valor            DECIMAL(10,2) NOT NULL,
    data_pagamento   DATE          NOT NULL,
    forma_pagamento  VARCHAR(20)   NOT NULL,
    mes_referencia   VARCHAR(7)    NOT NULL,

    CONSTRAINT fk_pagamento_matricula
        FOREIGN KEY (id_matricula) REFERENCES matricula(id_matricula),

    CONSTRAINT ck_pagamento_valor
        CHECK (valor > 0),
    CONSTRAINT ck_pagamento_forma
        CHECK (forma_pagamento IN ('PIX', 'CARTAO_CREDITO', 'CARTAO_DEBITO',
                                   'DINHEIRO', 'BOLETO')),
    CONSTRAINT ck_pagamento_mes
        CHECK (mes_referencia ~ '^[0-9]{4}-(0[1-9]|1[0-2])$')
);

-- ---------------------------------------------------------------------
-- 10. FICHA_TREINO
--     A ficha vigente e a que tem CURRENT_DATE entre data_inicio e
--     data_validade (nao existe coluna "vigente").
-- ---------------------------------------------------------------------
CREATE TABLE ficha_treino (
    id_ficha       INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_aluno       INT  NOT NULL,
    id_instrutor   INT  NOT NULL,
    data_inicio    DATE NOT NULL,
    data_validade  DATE NOT NULL,

    CONSTRAINT fk_ficha_aluno
        FOREIGN KEY (id_aluno)     REFERENCES aluno(id_aluno),
    CONSTRAINT fk_ficha_instrutor
        FOREIGN KEY (id_instrutor) REFERENCES instrutor(id_instrutor),

    CONSTRAINT ck_ficha_periodo
        CHECK (data_validade >= data_inicio)
);

-- ---------------------------------------------------------------------
-- 11. ITEM_FICHA
-- ---------------------------------------------------------------------
CREATE TABLE item_ficha (
    id_item_ficha  INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_ficha       INT          NOT NULL,
    id_exercicio   INT          NOT NULL,
    series         INT          NOT NULL,
    repeticoes     INT          NOT NULL,
    carga_kg       DECIMAL(6,2),

    CONSTRAINT fk_item_ficha
        FOREIGN KEY (id_ficha)     REFERENCES ficha_treino(id_ficha),
    CONSTRAINT fk_item_exercicio
        FOREIGN KEY (id_exercicio) REFERENCES exercicio(id_exercicio),

    CONSTRAINT uq_item_ficha_exercicio
        UNIQUE (id_ficha, id_exercicio),
    CONSTRAINT ck_item_series
        CHECK (series > 0),
    CONSTRAINT ck_item_repeticoes
        CHECK (repeticoes > 0),
    CONSTRAINT ck_item_carga
        CHECK (carga_kg IS NULL OR carga_kg >= 0)
);

-- ---------------------------------------------------------------------
-- 12. AULA
-- ---------------------------------------------------------------------
CREATE TABLE aula (
    id_aula        INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_modalidade  INT         NOT NULL,
    id_instrutor   INT         NOT NULL,
    dia_semana     VARCHAR(10) NOT NULL,
    horario        TIME        NOT NULL,
    capacidade     INT         NOT NULL,

    CONSTRAINT fk_aula_modalidade
        FOREIGN KEY (id_modalidade) REFERENCES modalidade(id_modalidade),
    CONSTRAINT fk_aula_instrutor
        FOREIGN KEY (id_instrutor)  REFERENCES instrutor(id_instrutor),

    CONSTRAINT ck_aula_dia
        CHECK (dia_semana IN ('SEGUNDA', 'TERCA', 'QUARTA', 'QUINTA',
                              'SEXTA', 'SABADO', 'DOMINGO')),
    CONSTRAINT ck_aula_capacidade
        CHECK (capacidade > 0),
    -- Um instrutor nao pode ter duas aulas no mesmo dia e horario
    CONSTRAINT uq_aula_instrutor_dia_horario
        UNIQUE (id_instrutor, dia_semana, horario)
);

-- ---------------------------------------------------------------------
-- 13. INSCRICAO_AULA
-- ---------------------------------------------------------------------
CREATE TABLE inscricao_aula (
    id_inscricao  INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_aluno      INT NOT NULL,
    id_aula       INT NOT NULL,

    CONSTRAINT fk_inscricao_aluno
        FOREIGN KEY (id_aluno) REFERENCES aluno(id_aluno),
    CONSTRAINT fk_inscricao_aula
        FOREIGN KEY (id_aula)  REFERENCES aula(id_aula),

    -- Um aluno nao pode se inscrever duas vezes na mesma aula
    CONSTRAINT uq_inscricao_aluno_aula
        UNIQUE (id_aluno, id_aula)
);


-- ---------------------------------------------------------------------
-- INDICES (consultas mais frequentes)
-- ---------------------------------------------------------------------
CREATE INDEX idx_checkin_aluno      ON checkin(id_aluno);
CREATE INDEX idx_checkin_data_hora  ON checkin(data_hora);
CREATE INDEX idx_matricula_aluno    ON matricula(id_aluno);
CREATE INDEX idx_matricula_registro ON matricula(data_registro);
CREATE INDEX idx_pagamento_matricula ON pagamento(id_matricula);
CREATE INDEX idx_ficha_aluno        ON ficha_treino(id_aluno);
CREATE INDEX idx_item_ficha         ON item_ficha(id_ficha);
CREATE INDEX idx_inscricao_aula     ON inscricao_aula(id_aula);