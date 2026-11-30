package academia.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Matrícula (ou renovação) de um aluno em um plano.
 * situacao (ativa, vencida, cancelada, futura) e renovavel são calculados na consulta.
 */
public record Matricula(int idMatricula, int idAluno, int idPlano, String aluno, String plano, BigDecimal valorMensal, LocalDate dataRegistro, LocalDate dataInicio, LocalDate dataFim, LocalDate dataCancelamento, String tipo, String situacao, boolean renovavel) {
}
