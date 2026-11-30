package academia.model;

import java.math.BigDecimal;

/** Exercício de uma ficha, com séries, repetições e carga (cargaKg pode ser nula). */
public record ItemFicha(int idItemFicha, int idExercicio, String exercicio, String grupoMuscular, int series, int repeticoes, BigDecimal cargaKg) {
}
