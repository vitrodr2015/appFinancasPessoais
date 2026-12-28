package br.com.financas.parcelamento;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.fatura.DiasDoCartao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** RN16: valor e data do parcelamento. */
class RegraRN16Test {

    private static Cronograma contrato(String data, int quantidade, int pagas, DiasDoCartao cartao) {
        return new Cronograma(LocalDate.parse(data), quantidade, pagas, new BigDecimal("200.00"), cartao);
    }

    private static Object[] vencimentos(Cronograma c) {
        return IntStream.rangeClosed(1, c.quantidade()).mapToObj(n -> c.vencimento(n).toString()).toArray();
    }

    @Test
    void doze_parcelasDe200ComSetePagasDevemMil() {
        var c = contrato("2027-01-10", 12, 7, null);
        assertThat(c.saldo()).isEqualByComparingTo("1000.00");
        assertThat(c.restantes()).isEqualTo(5);
        assertThat(c.proxima()).hasValue(8);
        assertThat(c.vencimento(8)).isEqualTo("2027-08-10");
        assertThat(c.quitacao()).isEqualTo("2027-12-10");
    }

    @Test
    void foraDoCartaoADataEOPrimeiroVencimento() {
        assertThat(vencimentos(contrato("2027-01-31", 3, 0, null)))
                .containsExactly("2027-01-31", "2027-02-28", "2027-03-31");
        assertThat(vencimentos(contrato("2027-11-29", 4, 0, null)))
                .containsExactly("2027-11-29", "2027-12-29", "2028-01-29", "2028-02-29");
    }

    @Test
    void noCartaoADataEADaCompra() {
        var cartao = new DiasDoCartao(5, 12);
        assertThat(vencimentos(contrato("2027-03-05", 3, 0, cartao)))
                .containsExactly("2027-04-12", "2027-05-12", "2027-06-12");
        assertThat(vencimentos(contrato("2027-03-04", 1, 0, cartao))).containsExactly("2027-03-12");
    }

    @Test
    void cartaoQueVenceNoDia31NaViradaDoAno() {
        assertThat(vencimentos(contrato("2026-11-10", 4, 0, new DiasDoCartao(20, 31))))
                .containsExactly("2026-11-30", "2026-12-31", "2027-01-31", "2027-02-28");
    }

    @Test
    void cadaParcelaEstaEmUmSoMes() {
        var c = contrato("2026-12-28", 3, 0, new DiasDoCartao(28, 5));
        assertThat(c.parcelaNoMes(YearMonth.of(2027, 1))).isEmpty();
        assertThat(c.parcelaNoMes(YearMonth.of(2027, 2))).hasValue(1);
        assertThat(c.parcelaNoMes(YearMonth.of(2027, 4))).hasValue(3);
        assertThat(c.parcelaNoMes(YearMonth.of(2027, 5))).isEmpty();
    }

    @Test
    void tudoPagoNaoTemSaldoNemProxima() {
        var c = contrato("2027-01-10", 60, 60, null);
        assertThat(c.saldo()).isEqualByComparingTo("0.00");
        assertThat(c.saldo().scale()).isEqualTo(2);
        assertThat(c.proxima()).isEmpty();
        assertThat(c.quitacao()).isEqualTo("2031-12-10");
    }
}
