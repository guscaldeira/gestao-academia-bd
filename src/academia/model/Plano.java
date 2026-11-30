package academia.model;

import java.math.BigDecimal;

/** Plano oferecido aos alunos. */
public record Plano(int idPlano, String nome, String descricao, BigDecimal valorMensal, int duracaoMeses, boolean ativo) {
}
