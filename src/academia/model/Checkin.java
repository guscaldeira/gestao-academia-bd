package academia.model;

import java.time.LocalDateTime;

/** Entrada de um aluno, registrada por um atendente. */
public record Checkin(int idCheckin, int idAluno, String aluno, int idAtendente, String atendente, LocalDateTime dataHora) {
}
