package academia.dao;

import academia.infra.Banco;
import academia.infra.ErroNegocio;
import academia.infra.Formato;
import academia.model.Matricula;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Matrículas, renovações e cancelamentos (HU11, HU12, HU13, HU14 e HU15). */
public class MatriculaDAO {

    /**
     * situacao e renovavel são calculados aqui (não existem como colunas):
     *  - cancelada: tem data de cancelamento; futura: ainda não começou; vencida: já terminou; ativa: em vigor.
     *  - renovavel: não cancelada, já começou, aluno ativo e sem matrícula posterior.
     */
    private static final String SELECT = """
            SELECT m.id_matricula, m.id_aluno, m.id_plano, a.nome AS aluno, p.nome AS plano, p.valor_mensal,
                   m.data_registro, m.data_inicio, m.data_fim, m.data_cancelamento, m.tipo,
                   CASE
                       WHEN m.data_cancelamento IS NOT NULL THEN 'cancelada'
                       WHEN CURRENT_DATE < m.data_inicio THEN 'futura'
                       WHEN CURRENT_DATE > m.data_fim THEN 'vencida'
                       ELSE 'ativa'
                   END AS situacao,
                   (m.data_cancelamento IS NULL AND a.ativo AND CURRENT_DATE >= m.data_inicio
                    AND NOT EXISTS (SELECT 1 FROM matricula x
                                    WHERE x.id_aluno = m.id_aluno
                                      AND x.data_cancelamento IS NULL
                                      AND x.data_inicio > m.data_inicio)) AS renovavel
            FROM matricula m
            JOIN aluno a ON a.id_aluno = m.id_aluno
            JOIN plano p ON p.id_plano = m.id_plano
            """;

    private static Matricula mapear(ResultSet rs) throws SQLException {
        return new Matricula(
                rs.getInt("id_matricula"),
                rs.getInt("id_aluno"),
                rs.getInt("id_plano"),
                rs.getString("aluno"),
                rs.getString("plano"),
                rs.getBigDecimal("valor_mensal"),
                rs.getObject("data_registro", LocalDate.class),
                rs.getObject("data_inicio", LocalDate.class),
                rs.getObject("data_fim", LocalDate.class),
                rs.getObject("data_cancelamento", LocalDate.class),
                rs.getString("tipo"),
                rs.getString("situacao"),
                rs.getBoolean("renovavel"));
    }

    // ================================================================= consultas

    /** Matrículas e renovações registradas no mês (HU13). */
    public List<Matricula> listarPorMes(YearMonth mes) throws SQLException {
        return Banco.consultar(SELECT + """
                WHERE m.data_registro >= ? AND m.data_registro < ?
                ORDER BY m.data_registro, a.nome, m.id_matricula""",
                MatriculaDAO::mapear, mes.atDay(1), mes.plusMonths(1).atDay(1));
    }

    public List<Matricula> listarPorAluno(int idAluno) throws SQLException {
        return Banco.consultar(SELECT + """
                WHERE m.id_aluno = ?
                ORDER BY m.data_inicio DESC, m.id_matricula DESC""", MatriculaDAO::mapear, idAluno);
    }

    public List<Matricula> listarTodas() throws SQLException {
        return Banco.consultar(SELECT + " ORDER BY m.data_inicio DESC, m.id_matricula DESC", MatriculaDAO::mapear);
    }

    public Matricula buscar(int id) throws SQLException {
        Matricula matricula = Banco.consultarUm(SELECT + " WHERE m.id_matricula = ?", MatriculaDAO::mapear, id).orElse(null);
        ErroNegocio.exigir(matricula != null, 404, "Matrícula não encontrada.");
        return matricula;
    }

    // ============================================================ nova matrícula

    /**
     * Matricula o aluno (tipo NOVA). A data de fim é calculada pela duração do plano.
     * Regras: aluno ativo, plano ativo e nenhuma outra matrícula em vigor no mesmo período.
     */
    public Matricula matricular(int idAluno, int idPlano, LocalDate inicio) throws SQLException {
        int id = Banco.transacao(c -> {
            travarAlunoAtivo(c, idAluno);
            int duracao = duracaoDoPlanoAtivo(c, idPlano);
            LocalDate fim = calcularFim(inicio, duracao);

            verificarSobreposicao(c, idAluno, inicio, fim);

            return Banco.inserir(c, """
                    INSERT INTO matricula (id_aluno, id_plano, data_inicio, data_fim, tipo)
                    VALUES (?, ?, ?, ?, 'NOVA') RETURNING id_matricula""", idAluno, idPlano, inicio, fim);
        });
        return buscar(id);
    }

    // ================================================================= renovação

    /**
     * Cria uma nova matrícula do tipo RENOVACAO a partir de uma anterior.
     * A nova vigência começa no dia seguinte ao fim da anterior (ou depois, se ela já venceu).
     */
    public Matricula renovar(int idAnterior, int idPlano, LocalDate inicio) throws SQLException {
        int id = Banco.transacao(c -> {
            Anterior anterior = travarAnterior(c, idAnterior);

            ErroNegocio.exigir(anterior.cancelamento() == null, "Uma matrícula cancelada não pode ser renovada.");
            ErroNegocio.exigir(!anterior.hoje().isBefore(anterior.inicio()),
                    "Esta matrícula ainda não começou, então não pode ser renovada.");

            travarAlunoAtivo(c, anterior.idAluno());

            boolean jaRenovada = Banco.consultarUm(c, """
                    SELECT 1 FROM matricula
                    WHERE id_aluno = ? AND data_cancelamento IS NULL AND data_inicio > ?""",
                    rs -> 1, anterior.idAluno(), anterior.inicio()).isPresent();
            ErroNegocio.exigir(!jaRenovada, "Esta matrícula já foi renovada.");

            LocalDate primeiroDiaPossivel = anterior.fim().plusDays(1);
            ErroNegocio.exigir(!inicio.isBefore(primeiroDiaPossivel),
                    "A nova vigência deve começar a partir de " + Formato.data(primeiroDiaPossivel) + ".");

            int duracao = duracaoDoPlanoAtivo(c, idPlano);
            LocalDate fim = calcularFim(inicio, duracao);
            verificarSobreposicao(c, anterior.idAluno(), inicio, fim);

            return Banco.inserir(c, """
                    INSERT INTO matricula (id_aluno, id_plano, data_inicio, data_fim, tipo)
                    VALUES (?, ?, ?, ?, 'RENOVACAO') RETURNING id_matricula""",
                    anterior.idAluno(), idPlano, inicio, fim);
        });
        return buscar(id);
    }

    // ================================================================ cancelamento

    /** Cancela a matrícula, registrando a data. O histórico e os pagamentos são mantidos. */
    public Matricula cancelar(int id) throws SQLException {
        Banco.transacao(c -> {
            Anterior matricula = travarAnterior(c, id);

            ErroNegocio.exigir(matricula.cancelamento() == null, "Esta matrícula já está cancelada.");
            ErroNegocio.exigir(!matricula.fim().isBefore(matricula.hoje()),
                    "Esta matrícula já venceu, então não precisa ser cancelada.");

            return Banco.atualizar(c, """
                    UPDATE matricula SET data_cancelamento = GREATEST(CURRENT_DATE, data_inicio)
                    WHERE id_matricula = ?""", id);
        });
        return buscar(id);
    }

    // ============================================================ apoio (regras)

    /** Dados de uma matrícula lidos com bloqueio, mais a data de hoje do banco. */
    private record Anterior(int idAluno, LocalDate inicio, LocalDate fim, LocalDate cancelamento, LocalDate hoje) {
    }

    private static Anterior travarAnterior(Connection c, int id) throws SQLException {
        Anterior matricula = Banco.consultarUm(c, """
                SELECT id_aluno, data_inicio, data_fim, data_cancelamento, CURRENT_DATE AS hoje
                FROM matricula WHERE id_matricula = ? FOR UPDATE""",
                rs -> new Anterior(rs.getInt("id_aluno"),
                        rs.getObject("data_inicio", LocalDate.class),
                        rs.getObject("data_fim", LocalDate.class),
                        rs.getObject("data_cancelamento", LocalDate.class),
                        rs.getObject("hoje", LocalDate.class)),
                id).orElse(null);
        ErroNegocio.exigir(matricula != null, 404, "Matrícula não encontrada.");
        return matricula;
    }

    /** Bloqueia a linha do aluno (evita duas matrículas simultâneas) e confere se está ativo. */
    private static void travarAlunoAtivo(Connection c, int idAluno) throws SQLException {
        Boolean ativo = Banco.consultarUm(c, "SELECT ativo FROM aluno WHERE id_aluno = ? FOR UPDATE",
                rs -> rs.getBoolean(1), idAluno).orElse(null);
        ErroNegocio.exigir(ativo != null, 404, "Aluno não encontrado.");
        ErroNegocio.exigir(ativo, "Aluno inativo não pode ser matriculado.");
    }

    private static int duracaoDoPlanoAtivo(Connection c, int idPlano) throws SQLException {
        record DadosPlano(int duracao, boolean ativo) {
        }
        DadosPlano plano = Banco.consultarUm(c, "SELECT duracao_meses, ativo FROM plano WHERE id_plano = ?",
                rs -> new DadosPlano(rs.getInt(1), rs.getBoolean(2)), idPlano).orElse(null);
        ErroNegocio.exigir(plano != null, 404, "Plano não encontrado.");
        ErroNegocio.exigir(plano.ativo(), "Este plano está desativado e não aceita novas matrículas.");
        return plano.duracao();
    }

    /** Ex.: início em 01/11 com plano de 1 mês termina em 30/11. */
    private static LocalDate calcularFim(LocalDate inicio, int duracaoMeses) {
        return inicio.plusMonths(duracaoMeses).minusDays(1);
    }

    /** O aluno não pode ter duas matrículas (não canceladas) cobrindo o mesmo período. */
    private static void verificarSobreposicao(Connection c, int idAluno, LocalDate inicio, LocalDate fim)
            throws SQLException {
        LocalDate[] existente = Banco.consultarUm(c, """
                SELECT data_inicio, data_fim FROM matricula
                WHERE id_aluno = ? AND data_cancelamento IS NULL AND data_inicio <= ? AND data_fim >= ?
                LIMIT 1""",
                rs -> new LocalDate[]{rs.getObject(1, LocalDate.class), rs.getObject(2, LocalDate.class)},
                idAluno, fim, inicio).orElse(null);

        if (existente != null) {
            ErroNegocio.exigir(false, "O aluno já tem uma matrícula de " + Formato.data(existente[0]) + " a "
                    + Formato.data(existente[1]) + ", que se sobrepõe a este período.");
        }
    }
}
