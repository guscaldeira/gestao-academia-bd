package academia.model;

import java.time.LocalDate;

/** Aluno cadastrado. situacaoMatricula é calculada: ativa, vencida, cancelada, futura ou sem matrícula. */
public record Aluno(int idAluno, String nome, String cpf, LocalDate dataNascimento, String telefone, String email, String endereco, boolean ativo, String situacaoMatricula) {
}
