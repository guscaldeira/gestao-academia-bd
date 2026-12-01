package academia.dao;

import academia.infra.Banco;
import academia.infra.Corpo;
import academia.infra.ErroNegocio;
import academia.infra.Validacao;
import academia.model.Aluno;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Acesso e regras dos alunos (HU01, HU02 e HU03). */
public class AlunoDAO {

    /**
     * A situação da matrícula não é uma coluna: é calculada aqui.
     * ativa = hoje dentro da vigência de uma matrícula não cancelada; senão vale a situação da última matrícula.
     */
    private static final String SELECT = """
            SELECT a.id_aluno, a.nome, a.cpf, a.data_nascimento, a.telefone, a.email, a.endereco, a.ativo,
                   CASE
                       WHEN EXISTS (SELECT 1 FROM matricula m
                                    WHERE m.id_aluno = a.id_aluno
                                      AND m.data_cancelamento IS NULL
                                      AND CURRENT_DATE BETWEEN m.data_inicio AND m.data_fim) THEN 'ativa'
                       WHEN u.id_matricula IS NULL THEN 'sem matrícula'
                       WHEN u.data_cancelamento IS NOT NULL THEN 'cancelada'
                       WHEN u.data_fim < CURRENT_DATE THEN 'vencida'
                       ELSE 'futura'
                   END AS situacao_matricula
            FROM aluno a
            LEFT JOIN LATERAL (SELECT m.id_matricula, m.data_fim, m.data_cancelamento
                               FROM matricula m
                               WHERE m.id_aluno = a.id_aluno
                               ORDER BY m.data_inicio DESC, m.id_matricula DESC
                               LIMIT 1) u ON TRUE
            """;

    private static Aluno mapear(ResultSet rs) throws SQLException {
        return new Aluno(
                rs.getInt("id_aluno"),
                rs.getString("nome"),
                rs.getString("cpf"),
                rs.getObject("data_nascimento", LocalDate.class),
                rs.getString("telefone"),
                rs.getString("email"),
                rs.getString("endereco"),
                rs.getBoolean("ativo"),
                rs.getString("situacao_matricula"));
    }

    /** status: ativos, inativos ou todos. busca: parte do nome ou do CPF (pode ser null). */
    public List<Aluno> listar(String status, String busca) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE TRUE");
        List<Object> parametros = new ArrayList<>();

        if (status.equals("ativos")) sql.append(" AND a.ativo = TRUE");
        if (status.equals("inativos")) sql.append(" AND a.ativo = FALSE");

        if (busca != null) {
            String padrao = "%" + busca.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            sql.append(" AND (a.nome ILIKE ? OR a.cpf LIKE ? OR replace(replace(a.cpf, '.', ''), '-', '') LIKE ?)");
            parametros.add(padrao);
            parametros.add(padrao);
            parametros.add(padrao);
        }

        sql.append(" ORDER BY a.nome");
        return Banco.consultar(sql.toString(), AlunoDAO::mapear, parametros.toArray());
    }

    public Aluno buscar(int id) throws SQLException {
        Aluno aluno = Banco.consultarUm(SELECT + " WHERE a.id_aluno = ?", AlunoDAO::mapear, id).orElse(null);
        ErroNegocio.exigir(aluno != null, 404, "Aluno não encontrado.");
        return aluno;
    }

    public Aluno inserir(Corpo corpo) throws SQLException {
        Object[] c = campos(corpo);
        int id = Banco.inserir("""
                INSERT INTO aluno (nome, cpf, data_nascimento, telefone, email, endereco)
                VALUES (?, ?, ?, ?, ?, ?) RETURNING id_aluno""", c);
        return buscar(id);
    }

    public Aluno atualizar(int id, Corpo corpo) throws SQLException {
        Object[] c = campos(corpo);
        int linhas = Banco.atualizar("""
                UPDATE aluno SET nome = ?, cpf = ?, data_nascimento = ?, telefone = ?, email = ?, endereco = ?
                WHERE id_aluno = ?""", c[0], c[1], c[2], c[3], c[4], c[5], id);
        ErroNegocio.exigir(linhas > 0, 404, "Aluno não encontrado.");
        return buscar(id);
    }

    /** Inativar mantém todo o histórico do aluno (HU03). */
    public Aluno definirAtivo(int id, boolean ativo) throws SQLException {
        int linhas = Banco.atualizar("UPDATE aluno SET ativo = ? WHERE id_aluno = ?", ativo, id);
        ErroNegocio.exigir(linhas > 0, 404, "Aluno não encontrado.");
        return buscar(id);
    }

    /** Valida os campos e devolve na ordem: nome, cpf, nascimento, telefone, email, endereço. */
    private static Object[] campos(Corpo corpo) {
        String nome = Validacao.tamanho(corpo.texto("nome", "nome completo"), 100, "nome");
        String cpf = Validacao.cpf(corpo.texto("cpf", "CPF"));
        LocalDate nascimento = corpo.dataOpcional("data_nascimento", "data de nascimento");
        ErroNegocio.exigir(nascimento == null || !nascimento.isAfter(LocalDate.now()),
                "A data de nascimento não pode ser futura.");
        String telefone = Validacao.tamanho(corpo.textoOpcional("telefone"), 20, "telefone");
        String email = Validacao.tamanho(Validacao.email(corpo.textoOpcional("email")), 100, "e-mail");
        String endereco = Validacao.tamanho(corpo.textoOpcional("endereco"), 200, "endereço");
        return new Object[]{nome, cpf, nascimento, telefone, email, endereco};
    }
}
