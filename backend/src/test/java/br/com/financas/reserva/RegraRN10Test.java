package br.com.financas.reserva;

import static br.com.financas.reserva.ModoReserva.CONTAS_PRIMEIRO;
import static br.com.financas.reserva.ModoReserva.RESERVA_PRIMEIRO;
import static br.com.financas.reserva.TipoAporte.PERCENTUAL;
import static br.com.financas.reserva.TipoAporte.VALOR_FIXO;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** RN10: aporte planejado. {@code comprometido} = despesas fixas + parcelas do mês. */
class RegraRN10Test {

    private static BigDecimal aporte(TipoAporte tipo, ModoReserva modo, String valor, String renda,
            String comprometido) {
        return AportePlanejado.de(tipo, modo, new BigDecimal(valor), new BigDecimal(renda),
                new BigDecimal(comprometido));
    }

    @Test
    void exemploDoDocumento() {
        assertThat(aporte(PERCENTUAL, RESERVA_PRIMEIRO, "10", "5000", "3000")).isEqualByComparingTo("500");
        assertThat(aporte(PERCENTUAL, CONTAS_PRIMEIRO, "10", "5000", "3000")).isEqualByComparingTo("200");
    }

    @Test
    void sobraNegativaDaAporteZero() {
        assertThat(aporte(PERCENTUAL, CONTAS_PRIMEIRO, "10", "5000", "5000.01")).isEqualByComparingTo("0");
    }

    @Test
    void valorFixoNaoDependeDoModoNemDaRenda() {
        for (ModoReserva modo : ModoReserva.values()) {
            assertThat(aporte(VALOR_FIXO, modo, "700.50", "500", "3000")).isEqualByComparingTo("700.50");
        }
    }

    @Test
    void arredondaAoCentavoMaisProximo() {
        // 33,33% de 100,05 = 33,346665
        assertThat(aporte(PERCENTUAL, RESERVA_PRIMEIRO, "33.33", "100.05", "0")).isEqualTo(new BigDecimal("33.35"));
        // meio centavo sobe: 10% de 0,05
        assertThat(aporte(PERCENTUAL, RESERVA_PRIMEIRO, "10", "0.05", "0")).isEqualTo(new BigDecimal("0.01"));
    }
}
