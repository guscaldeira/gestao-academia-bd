package academia.dao;

import academia.infra.Banco;
import academia.infra.Corpo;
import academia.infra.Validacao;
import academia.model.Exercicio;
import java.sql.SQLException;
import java.util.List;

/** Exercícios usados nas fichas de treino (HU23). O nome é único. */
public class ExercicioDAO {

    public List<Exercicio> listar() throws SQLException {
        return Banco.consultar("SELECT id_exercicio, nome, grupo_muscular FROM exercicio ORDER BY nome",
                rs -> new Exercicio(rs.getInt("id_exercicio"), rs.getString("nome"), rs.getString("grupo_muscular")));
    }

    public Exercicio inserir(Corpo corpo) throws SQLException {
        String nome = Validacao.tamanho(corpo.texto("nome", "nome do exercício"), 100, "nome");
        String grupo = Validacao.tamanho(corpo.textoOpcional("grupo_muscular"), 100, "grupo muscular");
        int id = Banco.inserir("""
                INSERT INTO exercicio (nome, grupo_muscular) VALUES (?, ?) RETURNING id_exercicio""", nome, grupo);
        return new Exercicio(id, nome, grupo);
    }
}
