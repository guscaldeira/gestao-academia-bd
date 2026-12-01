package academia.dao;

import academia.infra.Banco;
import academia.infra.Corpo;
import academia.infra.ErroNegocio;
import academia.infra.Validacao;
import academia.model.Atendente;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Acesso e regras dos atendentes / recepção (HU04, HU06 e HU07). */
public class AtendenteDAO {

    private static final String SELECT =
            "SELECT id_atendente, nome, cpf, telefone, turno, ativo FROM atendente";

    private static Atendente mapear(ResultSet rs) throws SQLException {
        return new Atendente(rs.getInt("id_atendente"), rs.getString("nome"), rs.getString("cpf"),
                rs.getString("telefone"), rs.getString("turno"), rs.getBoolean("ativo"));
    }

    public List<Atendente> listar(String status) throws SQLException {
        String filtro = switch (status) {
            case "ativos" -> " WHERE ativo = TRUE";
            case "inativos" -> " WHERE ativo = FALSE";
            default -> "";
        };
        return Banco.consultar(SELECT + filtro + " ORDER BY nome", AtendenteDAO::mapear);
    }

    public Atendente buscar(int id) throws SQLException {
        Atendente atendente = Banco.consultarUm(SELECT + " WHERE id_atendente = ?", AtendenteDAO::mapear, id).orElse(null);
        ErroNegocio.exigir(atendente != null, 404, "Atendente não encontrado.");
        return atendente;
    }

    public Atendente inserir(Corpo corpo) throws SQLException {
        Object[] c = campos(corpo);
        int id = Banco.inserir("""
                INSERT INTO atendente (nome, cpf, telefone, turno)
                VALUES (?, ?, ?, ?) RETURNING id_atendente""", c);
        return buscar(id);
    }

    public Atendente atualizar(int id, Corpo corpo) throws SQLException {
        Object[] c = campos(corpo);
        int linhas = Banco.atualizar("""
                UPDATE atendente SET nome = ?, cpf = ?, telefone = ?, turno = ?
                WHERE id_atendente = ?""", c[0], c[1], c[2], c[3], id);
        ErroNegocio.exigir(linhas > 0, 404, "Atendente não encontrado.");
        return buscar(id);
    }

    public Atendente definirAtivo(int id, boolean ativo) throws SQLException {
        int linhas = Banco.atualizar("UPDATE atendente SET ativo = ? WHERE id_atendente = ?", ativo, id);
        ErroNegocio.exigir(linhas > 0, 404, "Atendente não encontrado.");
        return buscar(id);
    }

    private static Object[] campos(Corpo corpo) {
        return new Object[]{
                Validacao.tamanho(corpo.texto("nome", "nome completo"), 100, "nome"),
                Validacao.cpf(corpo.texto("cpf", "CPF")),
                Validacao.tamanho(corpo.textoOpcional("telefone"), 20, "telefone"),
                Validacao.tamanho(corpo.textoOpcional("turno"), 30, "turno")
        };
    }
}
