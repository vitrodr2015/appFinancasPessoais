package br.com.financas.fatura;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** RN02. O mês em que o gasto conta é o do vencimento devolvido. */
class RegraRN02Test {

    @ParameterizedTest(name = "fecha {0}, vence {1}, compra {2}: vence {3}")
    @CsvSource({
        // os seis casos de docs/requisitos.md
        " 5, 12, 2027-03-04, 2027-03-12",
        " 5, 12, 2027-03-05, 2027-04-12",
        "28,  5, 2027-03-27, 2027-04-05",
        "28,  5, 2027-03-28, 2027-05-05",
        "10, 10, 2027-03-09, 2027-04-10",
        "31, 10, 2027-02-28, 2027-04-10",
    })
    void casosDoDocumento(int fechamento, int vencimento, LocalDate compra, LocalDate fatura) {
        assertThat(RegraDeFatura.vencimento(compra, fechamento, vencimento)).isEqualTo(fatura);
    }

    @ParameterizedTest(name = "fecha {0}, vence {1}, compra {2}: vence {3}")
    @CsvSource({
        // fevereiro e meses de 30 dias: o dia que não existe vira o último
        "31, 10, 2027-02-27, 2027-03-10",
        "30, 31, 2027-04-29, 2027-04-30",
        "30, 31, 2027-04-30, 2027-05-31",
        "30, 31, 2027-02-28, 2027-03-31",
        " 5, 31, 2027-02-04, 2027-02-28",
        "30, 31, 2027-02-27, 2027-02-28",
        // bissexto
        "29,  5, 2028-02-28, 2028-03-05",
        "29,  5, 2028-02-29, 2028-04-05",
        "31, 10, 2028-02-28, 2028-03-10",
        " 5, 31, 2028-02-01, 2028-02-29",
        // virada de ano
        "28,  5, 2026-12-28, 2027-02-05",
        "28,  5, 2026-12-27, 2027-01-05",
        " 5, 12, 2026-12-05, 2027-01-12",
        " 5, 12, 2026-12-04, 2026-12-12",
        "31, 31, 2026-12-31, 2027-02-28",
        // primeiro dia do mês com fechamento no dia 1
        " 1,  1, 2027-01-01, 2027-03-01",
        // além do último mês que a lista alcança
        "28,  5, 2102-12-31, 2103-02-05",
    })
    void bordas(int fechamento, int vencimento, LocalDate compra, LocalDate fatura) {
        assertThat(RegraDeFatura.vencimento(compra, fechamento, vencimento)).isEqualTo(fatura);
    }
}
