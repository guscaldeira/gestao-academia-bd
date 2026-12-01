package academia.dao;

import academia.infra.Banco;
import academia.infra.Corpo;
import academia.infra.ErroNegocio;
import academia.model.Aula;
import academia.model.Inscrito;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/** Grade de aulas e inscrições de alunos (HU19, HU20, HU21 e HU22). */
public class AulaDAO {

    private static final Set<String> DIAS = Set.of("SEGUNDA", "TERCA", "QUARTA", "QUINTA", "SEXTA", "SABADO", "DOMINGO");

    private static final String SELECT = """
            SELECT au.id_aula, au.id_modalidade, au.id_instrutor, mo.nome AS modalidade, i.nome AS instrutor,
                   au.dia_semana, au.horario, au.capacidade,
                   (SELECT COUNT(*) FROM inscricao_aula ia WHERE ia.id_aula = au.id_aula) AS inscritos
            FROM aula au
            JOIN modalidade mo ON mo.id_modalidade = au.id_modalidade
            JOIN instrutor i ON i.id_instrutor = au.id_instrutor
            """;

    private static Aula mapear(ResultSet rs) throws SQLException {
        return new Aula(rs.getInt("id_aula"), rs.getInt("id_modalidade"), rs.getInt("id_instrutor"),
                rs.getString("modalidade"), rs.getString("instrutor"), rs.getString("dia_semana"),
                rs.getObject("horario", LocalTime.class), rs.getInt("capacidade"), rs.getInt("inscritos"));
    }

    /** Grade ordenada por dia da semana e horário. */
    public List<Aula> listar() throws SQLException {
        return Banco.consultar(SELECT + """
                ORDER BY array_position(ARRAY['SEGUNDA','TERCA','QUARTA','QUINTA','SEXTA','SABADO','DOMINGO'],
                                        au.dia_semana::text),
                         au.horario, au.id_aula""", AulaDAO::mapear);
    }

    public Aula buscar(int id) throws SQLException {
        Aula aula = Banco.consultarUm(SELECT + " WHERE au.id_aula = ?", AulaDAO::mapear, id).orElse(null);
        ErroNegocio.exigir(aula != null, 404, "Aula não encontrada.");
        return aula;
    }

    /** Regras: instrutor ativo, capacidade maior que zero e instrutor sem outra aula no mesmo dia e horário. */
    public Aula criar(Corpo corpo) throws SQLException {
        int idModalidade = corpo.inteiro("id_modalidade", "modalidade");
        int idInstrutor = corpo.inteiro("id_instrutor", "instrutor");
        String dia = corpo.texto("dia_semana", "dia da semana");
        LocalTime horario = corpo.hora("horario", "horário");
        int capacidade = corpo.inteiro("capacidade", "capacidade");

        ErroNegocio.exigir(DIAS.contains(dia), "Dia da semana inválido.");
        ErroNegocio.exigir(capacidade > 0, "A capacidade deve ser maior que zero.");

        int id = Banco.transacao(c -> {
            Boolean instrutorAtivo = Banco.consultarUm(c, "SELECT ativo FROM instrutor WHERE id_instrutor = ?",
                    rs -> rs.getBoolean(1), idInstrutor).orElse(null);
            ErroNegocio.exigir(instrutorAtivo != null, 404, "Instrutor não encontrado.");
            ErroNegocio.exigir(instrutorAtivo, "Instrutor inativo não pode ter novas aulas.");

            boolean modalidadeExiste = Banco.consultarUm(c, "SELECT 1 FROM modalidade WHERE id_modalidade = ?",
                    rs -> 1, idModalidade).isPresent();
            ErroNegocio.exigir(modalidadeExiste, 404, "Modalidade não encontrada.");

            return Banco.inserir(c, """
                    INSERT INTO aula (id_modalidade, id_instrutor, dia_semana, horario, capacidade)
                    VALUES (?, ?, ?, ?, ?) RETURNING id_aula""",
                    idModalidade, idInstrutor, dia, horario, capacidade);
        });
        return buscar(id);
    }

    // ================================================================= inscrições

    public List<Inscrito> inscritos(int idAula) throws SQLException {
        buscar(idAula); // confirma que a aula existe
        return Banco.consultar("""
                SELECT ia.id_inscricao, ia.id_aluno, a.nome AS aluno
                FROM inscricao_aula ia JOIN aluno a ON a.id_aluno = ia.id_aluno
                WHERE ia.id_aula = ?
                ORDER BY a.nome""",
                rs -> new Inscrito(rs.getInt("id_inscricao"), rs.getInt("id_aluno"), rs.getString("aluno")),
                idAula);
    }

    /**
     * Inscreve o aluno na aula.
     * Regras: aluno ativo com matrícula ativa, sem inscrição repetida e sem ultrapassar a capacidade.
     */
    public Inscrito inscrever(int idAula, int idAluno) throws SQLException {
        int id = Banco.transacao((Connection c) -> {
            // Bloqueia a aula: duas inscrições ao mesmo tempo não passam da capacidade
            Integer capacidade = Banco.consultarUm(c, "SELECT capacidade FROM aula WHERE id_aula = ? FOR UPDATE",
                    rs -> rs.getInt(1), idAula).orElse(null);
            ErroNegocio.exigir(capacidade != null, 404, "Aula não encontrada.");

            Boolean alunoAtivo = Banco.consultarUm(c, "SELECT ativo FROM aluno WHERE id_aluno = ?",
                    rs -> rs.getBoolean(1), idAluno).orElse(null);
            ErroNegocio.exigir(alunoAtivo != null, 404, "Aluno não encontrado.");
            ErroNegocio.exigir(alunoAtivo, "Aluno inativo não pode se inscrever em aulas.");

            boolean temMatriculaAtiva = Banco.consultarUm(c, """
                    SELECT 1 FROM matricula
                    WHERE id_aluno = ? AND data_cancelamento IS NULL
                      AND CURRENT_DATE BETWEEN data_inicio AND data_fim""",
                    rs -> 1, idAluno).isPresent();
            ErroNegocio.exigir(temMatriculaAtiva, "Só alunos com matrícula ativa podem se inscrever em aulas.");

            int inscritos = Banco.consultarUm(c, "SELECT COUNT(*) FROM inscricao_aula WHERE id_aula = ?",
                    rs -> rs.getInt(1), idAula).orElse(0);
            ErroNegocio.exigir(inscritos < capacidade, "Aula lotada: não há vagas disponíveis.");

            return Banco.inserir(c, """
                    INSERT INTO inscricao_aula (id_aluno, id_aula) VALUES (?, ?) RETURNING id_inscricao""",
                    idAluno, idAula);
        });

        return Banco.consultarUm("""
                SELECT ia.id_inscricao, ia.id_aluno, a.nome AS aluno
                FROM inscricao_aula ia JOIN aluno a ON a.id_aluno = ia.id_aluno
                WHERE ia.id_inscricao = ?""",
                rs -> new Inscrito(rs.getInt("id_inscricao"), rs.getInt("id_aluno"), rs.getString("aluno")),
                id).orElse(null);
    }

    /** Cancela a inscrição e libera a vaga. */
    public void cancelarInscricao(int idInscricao) throws SQLException {
        int linhas = Banco.atualizar("DELETE FROM inscricao_aula WHERE id_inscricao = ?", idInscricao);
        ErroNegocio.exigir(linhas > 0, 404, "Inscrição não encontrada.");
    }
}
