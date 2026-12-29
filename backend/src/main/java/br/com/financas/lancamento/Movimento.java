package br.com.financas.lancamento;

import br.com.financas.categoria.TipoCategoria;
import java.math.BigDecimal;

/** O que entra nas contas do mês: o tipo (RN01) e o valor. */
public interface Movimento {

    TipoCategoria tipo();

    BigDecimal valor();

    /** RN14: registro de demonstração, que não entra em nenhum cálculo. */
    default boolean exemplo() {
        return false;
    }
}
