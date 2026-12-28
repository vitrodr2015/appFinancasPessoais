package br.com.financas.fixo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** RN03 e o período do fixo (FIX-02). */
class RegraRN03Test {

    private static final YearMonth JANEIRO = YearMonth.of(2027, 1);

    @ParameterizedTest
    @CsvSource({"2027-01,2027-01-31", "2027-02,2027-02-28", "2027-04,2027-04-30", "2027-12,2027-12-31",
        "2028-02,2028-02-29"})
    void diaQueNaoExisteUsaOUltimoDoMes(YearMonth mes, LocalDate esperada) {
        var fixo = new CalendarioDoFixo(31, JANEIRO, null, null);
        assertThat(fixo.dataEm(mes)).isEqualTo(esperada);
        assertThat(fixo.datasQueContamEm(mes)).containsExactly(esperada);
    }

    @Test
    void sohAconteceDoInicioAoFimInclusive() {
        var fixo = new CalendarioDoFixo(10, YearMonth.of(2026, 12), YearMonth.of(2027, 2), null);
        assertThat(fixo.datasQueContamEm(YearMonth.of(2026, 11))).isEmpty();
        assertThat(fixo.datasQueContamEm(YearMonth.of(2026, 12))).containsExactly(LocalDate.of(2026, 12, 10));
        assertThat(fixo.datasQueContamEm(YearMonth.of(2027, 2))).containsExactly(LocalDate.of(2027, 2, 10));
        assertThat(fixo.datasQueContamEm(YearMonth.of(2027, 3))).isEmpty();
        assertThat(fixo.vigente(YearMonth.of(2027, 3))).isFalse();
    }
}
