package academia.dao;

import academia.infra.Banco;
import academia.infra.Corpo;
import academia.infra.Validacao;
import academia.model.Modalidade;
import java.sql.SQLException;
import java.util.List;

/** Modalidades de aula (HU18). O nome é único. */
public class ModalidadeDAO {

    public List<Modalidade> listar() throws SQLException {
        return Banco.consultar("SELECT id_modalidade, nome FROM modalidade ORDER BY nome",
                rs -> new Modalidade(rs.getInt("id_modalidade"), rs.getString("nome")));
    }

    public Modalidade inserir(Corpo corpo) throws SQLException {
        String nome = Validacao.tamanho(corpo.texto("nome", "nome da modalidade"), 100, "nome");
        int id = Banco.inserir("INSERT INTO modalidade (nome) VALUES (?) RETURNING id_modalidade", nome);
        return new Modalidade(id, nome);
    }
}
