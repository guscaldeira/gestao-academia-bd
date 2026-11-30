package academia.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Pagamento de uma mensalidade (mesReferencia no formato AAAA-MM). */
public record Pagamento(int idPagamento, int idMatricula, int idAluno, String aluno, String plano, BigDecimal valor, LocalDate dataPagamento, String formaPagamento, String mesReferencia) {
}
