package academia.model;

/** Atendente / recepção. */
public record Atendente(int idAtendente, String nome, String cpf, String telefone, String turno, boolean ativo) {
}
