package academia.model;

import java.time.LocalTime;

/** Aula da grade. inscritos é a quantidade de alunos já inscritos. */
public record Aula(int idAula, int idModalidade, int idInstrutor, String modalidade, String instrutor, String diaSemana, LocalTime horario, int capacidade, int inscritos) {
}
