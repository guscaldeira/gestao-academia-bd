package academia.model;

import java.math.BigDecimal;

/** Mensalidade ainda não paga de uma matrícula em determinado mês. */
public record Pendencia(int idMatricula, int idAluno, String aluno, String plano, BigDecimal valorMensal) {
}
