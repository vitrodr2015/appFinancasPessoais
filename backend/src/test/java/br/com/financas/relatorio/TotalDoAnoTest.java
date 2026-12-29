package br.com.financas.relatorio;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.lancamento.ResumoDoMes;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** REL-02: o total anual é igual à soma dos 12 meses. */
class TotalDoAnoTest {

    private static BigDecimal v(String texto) {
        return new BigDecimal(texto);
    }

    @Test
    void totalEASomaDos12MesesComCentavos() {
        List<ResumoDoMes> meses = new ArrayList<>();
        for (int mes = 1; mes <= 12; mes++) {
            meses.add(new ResumoDoMes(v("1000.01"), v("333.33"), v("100.10"), v("0.05"), v("100.05"), v("566.63")));
        }

        ResumoDoMes total = ResumoDoMes.somar(meses);

        assertThat(total).isEqualTo(new ResumoDoMes(v("12000.12"), v("3999.96"), v("1201.20"), v("0.60"),
                v("1200.60"), v("6799.56")));
        // RN15 no ano é calculado sobre os totais
        assertThat(PercentualPoupado.de(total.reservaDoMes(), total.receitas())).hasToString("10.0");
    }

    @Test
    void anoSemNadaDaZero() {
        assertThat(ResumoDoMes.somar(List.of()).receitas()).hasToString("0.00");
    }
}
