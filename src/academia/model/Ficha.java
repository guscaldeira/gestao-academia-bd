package academia.model;

import java.time.LocalDate;
import java.util.List;

/** Ficha de treino de um aluno, com seus exercícios. */
public record Ficha(int idFicha, int idAluno, int idInstrutor, String aluno, String instrutor, LocalDate dataInicio, LocalDate dataValidade, List<ItemFicha> itens) {
}
