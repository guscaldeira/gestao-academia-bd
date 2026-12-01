package academia.dao;

import academia.infra.Banco;
import academia.infra.Corpo;
import academia.infra.ErroNegocio;
import academia.infra.Validacao;
import academia.model.Plano;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Acesso e regras dos planos (HU08, HU09 e HU10). */
public class PlanoDAO {

    private static final String SELECT =
            "SELECT id_plano, nome, descricao, valor_mensal, duracao_meses, ativo FROM plano";

    private static Plano mapear(ResultSet rs) throws SQLException {
        return new Plano(rs.getInt("id_plano"), rs.getString("nome"), rs.getString("descricao"),
                rs.getBigDecimal("valor_mensal"), rs.getInt("duracao_meses"), rs.getBoolean("ativo"));
    }

    public List<Plano> listar(String status) throws SQLException {
        String filtro = switch (status) {
            case "ativos" -> " WHERE ativo = TRUE";
            case "inativos" -> " WHERE ativo = FALSE";
            default -> "";
        };
        return Banco.consultar(SELECT + filtro + " ORDER BY valor_mensal, nome", PlanoDAO::mapear);
    }

    public Plano buscar(int id) throws SQLException {
        Plano plano = Banco.consultarUm(SELECT + " WHERE id_plano = ?", PlanoDAO::mapear, id).orElse(null);
        ErroNegocio.exigir(plano != null, 404, "Plano não encontrado.");
        return plano;
    }

    /** O plano nasce ativo. O valor deve ser maior que zero. */
    public Plano inserir(Corpo corpo) throws SQLException {
        String nome = Validacao.tamanho(corpo.texto("nome", "nome do plano"), 100, "nome");
        String descricao = corpo.textoOpcional("descricao");
        BigDecimal valor = corpo.decimal("valor_mensal", "valor mensal");
        int duracao = corpo.inteiro("duracao_meses", "duração em meses");

        ErroNegocio.exigir(valor.signum() > 0, "O valor mensal deve ser maior que zero.");
        ErroNegocio.exigir(valor.scale() <= 2 && valor.precision() - valor.scale() <= 8,
                "Valor mensal inválido (use no máximo 2 casas decimais).");
        ErroNegocio.exigir(duracao > 0, "A duração deve ser de pelo menos 1 mês.");

        int id = Banco.inserir("""
                INSERT INTO plano (nome, descricao, valor_mensal, duracao_meses)
                VALUES (?, ?, ?, ?) RETURNING id_plano""", nome, descricao, valor, duracao);
        return buscar(id);
    }

    /** Plano desativado não aparece para novas matrículas, mas mantém as antigas. */
    public Plano definirAtivo(int id, boolean ativo) throws SQLException {
        int linhas = Banco.atualizar("UPDATE plano SET ativo = ? WHERE id_plano = ?", ativo, id);
        ErroNegocio.exigir(linhas > 0, 404, "Plano não encontrado.");
        return buscar(id);
    }
}
