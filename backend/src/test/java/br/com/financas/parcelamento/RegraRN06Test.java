package br.com.financas.parcelamento;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;

/** RN06: parcela vencida em março e não paga segue em março, como atrasada. */
class RegraRN06Test {

    private final Cronograma contrato =
            new Cronograma(LocalDate.of(2027, 2, 10), 4, 1, new BigDecimal("50.00"), null);

    @Test
    void vencidaENaoPagaFicaAtrasadaNoMesDoVencimento() {
        LocalDate hoje = LocalDate.of(2027, 4, 10);
        assertThat(contrato.atrasada(2, hoje)).isTrue();
        assertThat(contrato.parcelaNoMes(YearMonth.of(2027, 3))).hasValue(2);
        assertThat(contrato.parcelaNoMes(YearMonth.of(2027, 4))).hasValue(3);
    }

    @Test
    void pagaNaoAtrasaEAQueVenceHojeTambemNao() {
        LocalDate hoje = LocalDate.of(2027, 4, 10);
        assertThat(contrato.atrasada(1, hoje)).isFalse();
        assertThat(contrato.atrasada(3, hoje)).isFalse();
        assertThat(contrato.atrasada(3, hoje.plusDays(1))).isTrue();
        assertThat(contrato.vencidas(hoje)).isEqualTo(2);
        assertThat(contrato.atrasadas(hoje)).isEqualTo(1);
    }
}
