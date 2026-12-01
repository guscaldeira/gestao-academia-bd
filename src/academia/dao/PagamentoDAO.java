package academia.dao;

import academia.infra.Banco;
import academia.infra.Corpo;
import academia.infra.ErroNegocio;
import academia.infra.Formato;
import academia.model.Pagamento;
import academia.model.Pendencia;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Pagamentos de mensalidades e mensalidades pendentes (HU27, HU28 e HU29). */
public class PagamentoDAO {

    private static final Set<String> FORMAS = Set.of("PIX", "CARTAO_CREDITO", "CARTAO_DEBITO", "DINHEIRO", "BOLETO");

    private static final String SELECT = """
            SELECT pg.id_pagamento, pg.id_matricula, m.id_aluno, a.nome AS aluno, p.nome AS plano,
                   pg.valor, pg.data_pagamento, pg.forma_pagamento, pg.mes_referencia
            FROM pagamento pg
            JOIN matricula m ON m.id_matricula = pg.id_matricula
            JOIN aluno a ON a.id_aluno = m.id_aluno
            JOIN plano p ON p.id_plano = m.id_plano
            """;

    private static Pagamento mapear(ResultSet rs) throws SQLException {
        return new Pagamento(rs.getInt("id_pagamento"), rs.getInt("id_matricula"), rs.getInt("id_aluno"),
                rs.getString("aluno"), rs.getString("plano"), rs.getBigDecimal("valor"),
                rs.getObject("data_pagamento", LocalDate.class), rs.getString("forma_pagamento"),
                rs.getString("mes_referencia"));
    }

    /** Pagamentos de todos os alunos ou de um aluno (idAluno pode ser null). */
    public List<Pagamento> listar(Integer idAluno) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT);
        List<Object> parametros = new ArrayList<>();
        if (idAluno != null) {
            sql.append(" WHERE m.id_aluno = ?");
            parametros.add(idAluno);
        }
        sql.append(" ORDER BY pg.mes_referencia DESC, pg.data_pagamento DESC, pg.id_pagamento DESC");
        return Banco.consultar(sql.toString(), PagamentoDAO::mapear, parametros.toArray());
    }

    /**
     * Mensalidades pendentes do mês: matrículas não canceladas que devem pagamento naquele mês
     * (do mês de início até a quantidade de meses do plano) e ainda não têm pagamento registrado.
     */
    public List<Pendencia> pendentes(YearMonth mes) throws SQLException {
        return Banco.consultar("""
                SELECT m.id_matricula, m.id_aluno, a.nome AS aluno, p.nome AS plano, p.valor_mensal
                FROM matricula m
                JOIN aluno a ON a.id_aluno = m.id_aluno
                JOIN plano p ON p.id_plano = m.id_plano
                WHERE m.data_cancelamento IS NULL
                  AND ? BETWEEN date_trunc('month', m.data_inicio)::date
                            AND (date_trunc('month', m.data_inicio) + (p.duracao_meses - 1) * INTERVAL '1 month')::date
                  AND NOT EXISTS (SELECT 1 FROM pagamento pg
                                  WHERE pg.id_matricula = m.id_matricula AND pg.mes_referencia = ?)
                ORDER BY a.nome, m.id_matricula""",
                rs -> new Pendencia(rs.getInt("id_matricula"), rs.getInt("id_aluno"), rs.getString("aluno"),
                        rs.getString("plano"), rs.getBigDecimal("valor_mensal")),
                mes.atDay(1), mes.toString());
    }

    /**
     * Registra o pagamento de uma mensalidade.
     * Regras: matrícula não cancelada, valor maior que zero, forma válida, mês dentro da vigência
     * e no máximo um pagamento por matrícula e mês.
     */
    public Pagamento registrar(Corpo corpo) throws SQLException {
        int idMatricula = corpo.inteiro("id_matricula", "matrícula");
        BigDecimal valor = corpo.decimal("valor", "valor");
        LocalDate data = corpo.data("data_pagamento", "data do pagamento");
        String forma = corpo.texto("forma_pagamento", "forma de pagamento");
        String referencia = corpo.texto("mes_referencia", "mês de referência");

        ErroNegocio.exigir(valor.signum() > 0, "O valor do pagamento deve ser maior que zero.");
        ErroNegocio.exigir(valor.scale() <= 2 && valor.precision() - valor.scale() <= 8,
                "Valor inválido (use no máximo 2 casas decimais).");
        ErroNegocio.exigir(!data.isAfter(LocalDate.now()), "A data do pagamento não pode ser futura.");
        ErroNegocio.exigir(FORMAS.contains(forma), "Forma de pagamento inválida.");
        ErroNegocio.exigir(referencia.matches("\\d{4}-(0[1-9]|1[0-2])"),
                "Mês de referência inválido. Use o formato AAAA-MM.");

        YearMonth mes = YearMonth.parse(referencia);

        int id = Banco.transacao(c -> {
            record Dados(LocalDate inicio, LocalDate cancelamento, int duracao) {
            }
            Dados m = Banco.consultarUm(c, """
                    SELECT m.data_inicio, m.data_cancelamento, p.duracao_meses
                    FROM matricula m JOIN plano p ON p.id_plano = m.id_plano
                    WHERE m.id_matricula = ? FOR UPDATE OF m""",
                    rs -> new Dados(rs.getObject(1, LocalDate.class), rs.getObject(2, LocalDate.class), rs.getInt(3)),
                    idMatricula).orElse(null);
            ErroNegocio.exigir(m != null, 404, "Matrícula não encontrada.");
            ErroNegocio.exigir(m.cancelamento() == null,
                    "Não é possível registrar pagamento de uma matrícula cancelada.");

            YearMonth primeiro = YearMonth.from(m.inicio());
            YearMonth ultimo = primeiro.plusMonths(m.duracao() - 1L);
            ErroNegocio.exigir(!mes.isBefore(primeiro) && !mes.isAfter(ultimo),
                    "O mês de referência deve estar entre " + Formato.mes(primeiro)
                            + " e " + Formato.mes(ultimo) + ", que é a vigência desta matrícula.");

            boolean jaPago = Banco.consultarUm(c,
                    "SELECT 1 FROM pagamento WHERE id_matricula = ? AND mes_referencia = ?",
                    rs -> 1, idMatricula, mes.toString()).isPresent();
            ErroNegocio.exigir(!jaPago, "Já existe um pagamento desta matrícula para " + Formato.mes(mes) + ".");

            return Banco.inserir(c, """
                    INSERT INTO pagamento (id_matricula, valor, data_pagamento, forma_pagamento, mes_referencia)
                    VALUES (?, ?, ?, ?, ?) RETURNING id_pagamento""",
                    idMatricula, valor, data, forma, mes.toString());
        });

        return Banco.consultarUm(SELECT + " WHERE pg.id_pagamento = ?", PagamentoDAO::mapear, id).orElse(null);
    }
}
