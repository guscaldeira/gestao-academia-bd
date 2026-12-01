package academia.dao;

import academia.infra.Banco;
import academia.infra.ErroNegocio;
import academia.model.Checkin;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Check-ins / presenças (HU15, HU16 e HU17). */
public class CheckinDAO {

    private static final String SELECT = """
            SELECT c.id_checkin, c.id_aluno, a.nome AS aluno, c.id_atendente, t.nome AS atendente, c.data_hora
            FROM checkin c
            JOIN aluno a ON a.id_aluno = c.id_aluno
            JOIN atendente t ON t.id_atendente = c.id_atendente
            """;

    private static Checkin mapear(ResultSet rs) throws SQLException {
        return new Checkin(rs.getInt("id_checkin"), rs.getInt("id_aluno"), rs.getString("aluno"),
                rs.getInt("id_atendente"), rs.getString("atendente"),
                rs.getObject("data_hora", LocalDateTime.class));
    }

    /** Filtros opcionais (podem ser null): data do check-in e aluno. Mais recentes primeiro. */
    public List<Checkin> listar(LocalDate data, Integer idAluno) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE TRUE");
        List<Object> parametros = new ArrayList<>();

        if (data != null) {
            sql.append(" AND c.data_hora >= ? AND c.data_hora < ?");
            parametros.add(data.atStartOfDay());
            parametros.add(data.plusDays(1).atStartOfDay());
        }
        if (idAluno != null) {
            sql.append(" AND c.id_aluno = ?");
            parametros.add(idAluno);
        }

        sql.append(" ORDER BY c.data_hora DESC, c.id_checkin DESC");
        return Banco.consultar(sql.toString(), CheckinDAO::mapear, parametros.toArray());
    }

    /**
     * Registra a entrada (data e hora gravadas pelo banco).
     * Regras: aluno ativo, atendente ativo e aluno com matrícula ativa; caso contrário a entrada é bloqueada.
     */
    public Checkin registrar(int idAluno, int idAtendente) throws SQLException {
        int id = Banco.transacao((Connection c) -> {
            Boolean alunoAtivo = Banco.consultarUm(c, "SELECT ativo FROM aluno WHERE id_aluno = ?",
                    rs -> rs.getBoolean(1), idAluno).orElse(null);
            ErroNegocio.exigir(alunoAtivo != null, 404, "Aluno não encontrado.");
            ErroNegocio.exigir(alunoAtivo, "Aluno inativo. Entrada bloqueada.");

            Boolean atendenteAtivo = Banco.consultarUm(c, "SELECT ativo FROM atendente WHERE id_atendente = ?",
                    rs -> rs.getBoolean(1), idAtendente).orElse(null);
            ErroNegocio.exigir(atendenteAtivo != null, 404, "Atendente não encontrado.");
            ErroNegocio.exigir(atendenteAtivo, "Atendente inativo não pode registrar check-in.");

            boolean temMatriculaAtiva = Banco.consultarUm(c, """
                    SELECT 1 FROM matricula
                    WHERE id_aluno = ? AND data_cancelamento IS NULL
                      AND CURRENT_DATE BETWEEN data_inicio AND data_fim""",
                    rs -> 1, idAluno).isPresent();
            ErroNegocio.exigir(temMatriculaAtiva, "O aluno não possui matrícula ativa. Entrada bloqueada.");

            return Banco.inserir(c, """
                    INSERT INTO checkin (id_aluno, id_atendente) VALUES (?, ?) RETURNING id_checkin""",
                    idAluno, idAtendente);
        });

        return Banco.consultarUm(SELECT + " WHERE c.id_checkin = ?", CheckinDAO::mapear, id).orElse(null);
    }
}
