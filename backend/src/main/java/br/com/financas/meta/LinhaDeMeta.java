package br.com.financas.meta;

import br.com.financas.categoria.Categoria;
import java.math.BigDecimal;

/**
 * Uma categoria de despesa no mês. {@code meta} é a editada ou, sem edição, a sugerida. {@code parcelas} e
 * {@code realizado} são o que já está comprometido com parcelas e o que foi gasto.
 */
public record LinhaDeMeta(Categoria categoria, BigDecimal sugerida, BigDecimal meta, boolean editada,
        BigDecimal parcelas, BigDecimal realizado) {
}
