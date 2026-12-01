package academia.infra;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acesso ao PostgreSQL via JDBC.
 * Reúne a conexão e métodos auxiliares para consultar, inserir e atualizar,
 * sempre com PreparedStatement (evita SQL injection).
 */
public final class Banco {

    private static final String URL = Config.texto("banco.url", "jdbc:postgresql://localhost:5432/academia");
    private static final String USUARIO = Config.texto("banco.usuario", "postgres");
    private static final String SENHA = Config.texto("banco.senha", "postgres");

    private Banco() {
    }

    /** Converte uma linha do ResultSet em um objeto. */
    @FunctionalInterface
    public interface Mapeador<T> {
        T mapear(ResultSet rs) throws SQLException;
    }

    /** Bloco de código executado dentro de uma transação. */
    @FunctionalInterface
    public interface Transacao<T> {
        T executar(Connection conexao) throws SQLException;
    }

    public static Connection conectar() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, SENHA);
    }

    public static String urlConfigurada() {
        return URL;
    }

    /** Tenta conectar no banco. Devolve null se deu certo, ou o motivo da falha. */
    public static String testarConexao() {
        try (Connection conexao = conectar()) {
            return conexao.isValid(2) ? null : "A conexão não respondeu.";
        } catch (SQLException e) {
            return e.getMessage();
        }
    }

    /** Executa o bloco numa transação: confirma (commit) se der certo, desfaz (rollback) se der erro. */
    public static <T> T transacao(Transacao<T> bloco) throws SQLException {
        try (Connection conexao = conectar()) {
            conexao.setAutoCommit(false);
            try {
                T resultado = bloco.executar(conexao);
                conexao.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                conexao.rollback();
                throw e;
            }
        }
    }

    // ---------------------------------------------------------------- consultas

    public static <T> List<T> consultar(String sql, Mapeador<T> mapeador, Object... parametros) throws SQLException {
        try (Connection conexao = conectar()) {
            return consultar(conexao, sql, mapeador, parametros);
        }
    }

    public static <T> List<T> consultar(Connection conexao, String sql, Mapeador<T> mapeador, Object... parametros)
            throws SQLException {
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(mapeador.mapear(rs));
                }
                return lista;
            }
        }
    }

    public static <T> Optional<T> consultarUm(String sql, Mapeador<T> mapeador, Object... parametros) throws SQLException {
        return consultar(sql, mapeador, parametros).stream().findFirst();
    }

    public static <T> Optional<T> consultarUm(Connection conexao, String sql, Mapeador<T> mapeador, Object... parametros)
            throws SQLException {
        return consultar(conexao, sql, mapeador, parametros).stream().findFirst();
    }

    // ------------------------------------------------------ inserir e atualizar

    /** INSERT, UPDATE ou DELETE. Devolve quantas linhas foram afetadas. */
    public static int atualizar(String sql, Object... parametros) throws SQLException {
        try (Connection conexao = conectar()) {
            return atualizar(conexao, sql, parametros);
        }
    }

    public static int atualizar(Connection conexao, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, parametros);
            return ps.executeUpdate();
        }
    }

    /** INSERT ... RETURNING id: devolve o id gerado pelo banco. */
    public static int inserir(Connection conexao, String sql, Object... parametros) throws SQLException {
        return consultarUm(conexao, sql, rs -> rs.getInt(1), parametros).orElseThrow();
    }

    public static int inserir(String sql, Object... parametros) throws SQLException {
        try (Connection conexao = conectar()) {
            return inserir(conexao, sql, parametros);
        }
    }

    private static void preencher(PreparedStatement ps, Object[] parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            ps.setObject(i + 1, parametros[i]);
        }
    }
}
