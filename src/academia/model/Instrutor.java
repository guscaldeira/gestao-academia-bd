package academia.model;

/** Instrutor (com registro profissional CREF). */
public record Instrutor(int idInstrutor, String nome, String cpf, String telefone, String cref, String especialidade, boolean ativo) {
}
