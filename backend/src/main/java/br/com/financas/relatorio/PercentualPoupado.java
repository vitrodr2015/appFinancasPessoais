package br.com.financas.relatorio;

import br.com.financas.comum.Percentual;
import java.math.BigDecimal;

/** RN15: (guardado − retirado) ÷ receitas, com uma casa. */
final class PercentualPoupado {

    private PercentualPoupado() {
    }

    /** {@code null} sem receita: a tela mostra "—". */
    static BigDecimal de(BigDecimal reserva, BigDecimal receitas) {
        return Percentual.de(reserva, receitas);
    }
}
