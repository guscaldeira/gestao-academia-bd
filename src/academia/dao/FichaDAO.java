package academia.dao;

import academia.infra.Banco;
import academia.infra.Corpo;
import academia.infra.ErroNegocio;
import academia.infra.Formato;
import academia.model.Ficha;
import academia.model.ItemFicha;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Fichas de treino e seus exercícios (HU24, HU25 e HU26). */
public class FichaDAO {

    private static final String SELECT = """
            SELECT f.id_ficha, f.id_aluno, f.id_instrutor, a.nome AS aluno, i.nome AS instrutor,
                   f.data_inicio, f.data_validade
            FROM ficha_treino f
            JOIN aluno a ON a.id_aluno = f.id_aluno
            JOIN instrutor i ON i.id_instrutor = f.id_instrutor
            """;

    private record Base(int idFicha, int idAluno, int idInstrutor, String aluno, String instrutor,
                        LocalDate inicio, LocalDate validade) {
    }

    private record ItemEntrada(int idExercicio, int series, int repeticoes, BigDecimal carga) {
    }

    // ================================================================= consultas

    /** Fichas (mais recentes primeiro) de todos os alunos ou de um aluno (idAluno pode ser null). */
    public List<Ficha> listar(Integer idAluno) throws SQLException {
        if (idAluno == null) {
            return Banco.transacao(c -> carregar(c, SELECT + " ORDER BY f.data_inicio DESC, f.id_ficha DESC"));
        }
        return Banco.transacao(c ->
                carregar(c, SELECT + " WHERE f.id_aluno = ? ORDER BY f.data_inicio DESC, f.id_ficha DESC", idAluno));
    }

    public Ficha buscar(int id) throws SQLException {
        Ficha ficha = Banco.transacao(c ->
                carregar(c, SELECT + " WHERE f.id_ficha = ?", id).stream().findFirst().orElse(null));
        ErroNegocio.exigir(ficha != null, 404, "Ficha não encontrada.");
        return ficha;
    }

    private List<Ficha> carregar(Connection c, String sql, Object... parametros) throws SQLException {
        List<Base> bases = Banco.consultar(c, sql,
                rs -> new Base(rs.getInt("id_ficha"), rs.getInt("id_aluno"), rs.getInt("id_instrutor"),
                        rs.getString("aluno"), rs.getString("instrutor"),
                        rs.getObject("data_inicio", LocalDate.class), rs.getObject("data_validade", LocalDate.class)),
                parametros);

        List<Ficha> fichas = new ArrayList<>();
        for (Base b : bases) {
            fichas.add(new Ficha(b.idFicha(), b.idAluno(), b.idInstrutor(), b.aluno(), b.instrutor(),
                    b.inicio(), b.validade(), itens(c, b.idFicha())));
        }
        return fichas;
    }

    private List<ItemFicha> itens(Connection c, int idFicha) throws SQLException {
        return Banco.consultar(c, """
                SELECT it.id_item_ficha, it.id_exercicio, e.nome AS exercicio, e.grupo_muscular,
                       it.series, it.repeticoes, it.carga_kg
                FROM item_ficha it JOIN exercicio e ON e.id_exercicio = it.id_exercicio
                WHERE it.id_ficha = ?
                ORDER BY it.id_item_ficha""",
                rs -> new ItemFicha(rs.getInt("id_item_ficha"), rs.getInt("id_exercicio"), rs.getString("exercicio"),
                        rs.getString("grupo_muscular"), rs.getInt("series"), rs.getInt("repeticoes"),
                        rs.getBigDecimal("carga_kg")),
                idFicha);
    }

    // ===================================================================== criar

    /**
     * Cria a ficha com seus exercícios (tudo numa transação).
     * Regras: aluno e instrutor ativos, validade não anterior ao início, ao menos um exercício
     * e nenhuma outra ficha do aluno no mesmo período (só uma ficha vigente por vez).
     */
    public Ficha criar(Corpo corpo) throws SQLException {
        int idAluno = corpo.inteiro("id_aluno", "aluno");
        int idInstrutor = corpo.inteiro("id_instrutor", "instrutor");
        LocalDate inicio = corpo.data("data_inicio", "data de início");
        LocalDate validade = corpo.data("data_validade", "validade");
        List<ItemEntrada> itens = lerItens(corpo);

        ErroNegocio.exigir(!validade.isBefore(inicio), "A validade não pode ser anterior à data de início.");

        int id = Banco.transacao(c -> {
            Boolean alunoAtivo = Banco.consultarUm(c, "SELECT ativo FROM aluno WHERE id_aluno = ? FOR UPDATE",
                    rs -> rs.getBoolean(1), idAluno).orElse(null);
            ErroNegocio.exigir(alunoAtivo != null, 404, "Aluno não encontrado.");
            ErroNegocio.exigir(alunoAtivo, "Aluno inativo não pode receber ficha de treino.");

            Boolean instrutorAtivo = Banco.consultarUm(c, "SELECT ativo FROM instrutor WHERE id_instrutor = ?",
                    rs -> rs.getBoolean(1), idInstrutor).orElse(null);
            ErroNegocio.exigir(instrutorAtivo != null, 404, "Instrutor não encontrado.");
            ErroNegocio.exigir(instrutorAtivo, "Instrutor inativo não pode elaborar fichas.");

            LocalDate[] existente = Banco.consultarUm(c, """
                    SELECT data_inicio, data_validade FROM ficha_treino
                    WHERE id_aluno = ? AND data_inicio <= ? AND data_validade >= ? LIMIT 1""",
                    rs -> new LocalDate[]{rs.getObject(1, LocalDate.class), rs.getObject(2, LocalDate.class)},
                    idAluno, validade, inicio).orElse(null);
            if (existente != null) {
                ErroNegocio.exigir(false, "O aluno já tem uma ficha de " + Formato.data(existente[0]) + " a "
                        + Formato.data(existente[1]) + ", que se sobrepõe a este período. Ajuste as datas.");
            }

            int idFicha = Banco.inserir(c, """
                    INSERT INTO ficha_treino (id_aluno, id_instrutor, data_inicio, data_validade)
                    VALUES (?, ?, ?, ?) RETURNING id_ficha""", idAluno, idInstrutor, inicio, validade);
            inserirItens(c, idFicha, itens);
            return idFicha;
        });
        return buscar(id);
    }

    // ================================================================== atualizar

    /** Substitui os exercícios da ficha. Só a ficha vigente pode ser alterada; as antigas ficam no histórico. */
    public Ficha atualizarItens(int idFicha, Corpo corpo) throws SQLException {
        List<ItemEntrada> itens = lerItens(corpo);

        Banco.transacao(c -> {
            Boolean vigente = Banco.consultarUm(c, """
                    SELECT CURRENT_DATE BETWEEN data_inicio AND data_validade
                    FROM ficha_treino WHERE id_ficha = ? FOR UPDATE""",
                    rs -> rs.getBoolean(1), idFicha).orElse(null);
            ErroNegocio.exigir(vigente != null, 404, "Ficha não encontrada.");
            ErroNegocio.exigir(vigente, "Só a ficha vigente pode ser atualizada. Fichas antigas ficam no histórico.");

            Banco.atualizar(c, "DELETE FROM item_ficha WHERE id_ficha = ?", idFicha);
            inserirItens(c, idFicha, itens);
            return null;
        });
        return buscar(idFicha);
    }

    // ============================================================ apoio (itens)

    private static List<ItemEntrada> lerItens(Corpo corpo) {
        List<Corpo> lista = corpo.lista("itens", "exercícios da ficha");
        ErroNegocio.exigir(!lista.isEmpty(), "A ficha precisa ter pelo menos um exercício.");

        List<ItemEntrada> itens = new ArrayList<>();
        Set<Integer> usados = new HashSet<>();

        for (Corpo item : lista) {
            int idExercicio = item.inteiro("id_exercicio", "exercício");
            int series = item.inteiro("series", "séries");
            int repeticoes = item.inteiro("repeticoes", "repetições");
            BigDecimal carga = item.decimalOpcional("carga_kg", "carga");

            ErroNegocio.exigir(series > 0, "As séries devem ser maiores que zero.");
            ErroNegocio.exigir(repeticoes > 0, "As repetições devem ser maiores que zero.");
            ErroNegocio.exigir(carga == null || (carga.signum() >= 0 && carga.scale() <= 2
                    && carga.compareTo(new BigDecimal("9999.99")) <= 0), "A carga deve estar entre 0 e 9999,99 kg.");

            boolean exercicioNovo = usados.add(idExercicio);
            ErroNegocio.exigir(exercicioNovo, "O mesmo exercício não pode aparecer duas vezes na ficha.");
            itens.add(new ItemEntrada(idExercicio, series, repeticoes, carga));
        }
        return itens;
    }

    private static void inserirItens(Connection c, int idFicha, List<ItemEntrada> itens) throws SQLException {
        for (ItemEntrada item : itens) {
            Banco.atualizar(c, """
                    INSERT INTO item_ficha (id_ficha, id_exercicio, series, repeticoes, carga_kg)
                    VALUES (?, ?, ?, ?, ?)""", idFicha, item.idExercicio(), item.series(), item.repeticoes(), item.carga());
        }
    }
}
