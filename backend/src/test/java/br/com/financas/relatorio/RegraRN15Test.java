package br.com.financas.relatorio;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** RN15: (guardado − retirado) ÷ receitas. */
class RegraRN15Test {

    private static BigDecimal v(String texto) {
        return new BigDecimal(texto);
    }

    @Test
    void exemploDoDocumento() {
        // (500 − 100) ÷ 5.000 = 8%
        assertThat(PercentualPoupado.de(v("500.00").subtract(v("100.00")), v("5000.00"))).isEqualByComparingTo("8.0");
    }

    @Test
    void mesSemReceitaNaoTemPercentual() {
        assertThat(PercentualPoupado.de(v("400.00"), v("0.00"))).isNull();
        assertThat(PercentualPoupado.de(v("0.00"), v("0.00"))).isNull();
    }

    @ParameterizedTest
    @CsvSource({"-500.00, 1000.00, -50.0", "0.00, 1000.00, 0.0", "1.00, 3.00, 33.3", "2.00, 3.00, 66.7",
        "1500.00, 1000.00, 150.0", "-0.01, 1000.00, 0.0", "0.50, 1000.00, 0.1"})
    void umaCasaComRetiradaNegativaEArredondamento(String reserva, String receitas, String esperado) {
        assertThat(PercentualPoupado.de(v(reserva), v(receitas))).hasToString(esperado);
    }
}
