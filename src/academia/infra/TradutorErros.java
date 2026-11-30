package academia.infra;
import java.sql.SQLException;
import java.util.Map;
import org.postgresql.util.PSQLException;

/**
 * Transforma erros do PostgreSQL em mensagens amigáveis para o usuário.
 * Assim as regras criadas no DDL (UNIQUE, CHECK, FK) também aparecem de forma clara na tela.
 */

final class TradutorErros {
    
    private static final Map<String, String> UNICOS = Map.of("aluno_cpf_key", "Já existe um aluno cadastrado com este CPF.", "atendente_cpf_key", "Já existe um atendente cadastrado com este CPF.", "instrutor_cpf_key", "Já existe um instrutor cadastrado com este CPF.", "instrutor_cref_key", "Já existe um instrutor cadastrado com este CREF.", "modalidade_nome_key", "Já existe uma modalidade com este nome.", "exercicio_nome_key", "Já existe um exercício com este nome.", "uq_aula_instrutor_dia_horario", "Este instrutor já tem uma aula neste dia e horário.", "uq_inscricao_aluno_aula", "Este aluno já está inscrito nesta aula.", "uq_item_ficha_exercicio", "O mesmo exercício não pode aparecer duas vezes na ficha.");

    private TradutorErros() {
    }

    /** Devolve o erro de negócio correspondente, ou null se for um erro inesperado. */
    static ErroNegocio traduzir(SQLException e) {
        String estado = e.getSQLState() == null ? "" : e.getSQLState();
        String restricao = "";
        if (e instanceof PSQLException p && p.getServerErrorMessage() != null
                && p.getServerErrorMessage().getConstraint() != null) {
            restricao = p.getServerErrorMessage().getConstraint();
        }

        return switch (estado) {
            case "23505" -> new ErroNegocio(409, UNICOS.getOrDefault(restricao, "Já existe um registro com estes dados."));
            case "23503" -> new ErroNegocio(409, "Um dos registros informados não existe ou está em uso.");
            case "23514" -> new ErroNegocio(400, "Algum valor informado não é permitido (" + restricao + ").");
            case "23502" -> new ErroNegocio(400, "Falta preencher algum campo obrigatório.");
            case "22001" -> new ErroNegocio(400, "Algum campo excede o tamanho permitido.");
            case "22P02", "22007", "22008", "22003" -> new ErroNegocio(400, "Algum valor informado é inválido.");
            default -> null;
        };
    }
}
