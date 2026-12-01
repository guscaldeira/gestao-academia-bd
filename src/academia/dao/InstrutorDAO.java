package academia.dao;

import academia.infra.Banco;
import academia.infra.Corpo;
import academia.infra.ErroNegocio;
import academia.infra.Validacao;
import academia.model.Instrutor;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Acesso e regras dos instrutores (HU05, HU06 e HU07). */
public class InstrutorDAO {

    private static final String SELECT =
            "SELECT id_instrutor, nome, cpf, telefone, cref, especialidade, ativo FROM instrutor";

    private static Instrutor mapear(ResultSet rs) throws SQLException {
        return new Instrutor(rs.getInt("id_instrutor"), rs.getString("nome"), rs.getString("cpf"),
                rs.getString("telefone"), rs.getString("cref"), rs.getString("especialidade"),
                rs.getBoolean("ativo"));
    }

    public List<Instrutor> listar(String status) throws SQLException {
        String filtro = switch (status) {
            case "ativos" -> " WHERE ativo = TRUE";
            case "inativos" -> " WHERE ativo = FALSE";
            default -> "";
        };
        return Banco.consultar(SELECT + filtro + " ORDER BY nome", InstrutorDAO::mapear);
    }

    public Instrutor buscar(int id) throws SQLException {
        Instrutor instrutor = Banco.consultarUm(SELECT + " WHERE id_instrutor = ?", InstrutorDAO::mapear, id).orElse(null);
        ErroNegocio.exigir(instrutor != null, 404, "Instrutor não encontrado.");
        return instrutor;
    }

    public Instrutor inserir(Corpo corpo) throws SQLException {
        Object[] c = campos(corpo);
        int id = Banco.inserir("""
                INSERT INTO instrutor (nome, cpf, telefone, cref, especialidade)
                VALUES (?, ?, ?, ?, ?) RETURNING id_instrutor""", c);
        return buscar(id);
    }

    public Instrutor atualizar(int id, Corpo corpo) throws SQLException {
        Object[] c = campos(corpo);
        int linhas = Banco.atualizar("""
                UPDATE instrutor SET nome = ?, cpf = ?, telefone = ?, cref = ?, especialidade = ?
                WHERE id_instrutor = ?""", c[0], c[1], c[2], c[3], c[4], id);
        ErroNegocio.exigir(linhas > 0, 404, "Instrutor não encontrado.");
        return buscar(id);
    }

    public Instrutor definirAtivo(int id, boolean ativo) throws SQLException {
        int linhas = Banco.atualizar("UPDATE instrutor SET ativo = ? WHERE id_instrutor = ?", ativo, id);
        ErroNegocio.exigir(linhas > 0, 404, "Instrutor não encontrado.");
        return buscar(id);
    }

    private static Object[] campos(Corpo corpo) {
        return new Object[]{
                Validacao.tamanho(corpo.texto("nome", "nome completo"), 100, "nome"),
                Validacao.cpf(corpo.texto("cpf", "CPF")),
                Validacao.tamanho(corpo.textoOpcional("telefone"), 20, "telefone"),
                Validacao.tamanho(corpo.texto("cref", "CREF"), 30, "CREF"),
                Validacao.tamanho(corpo.textoOpcional("especialidade"), 100, "especialidade")
        };
    }
}
