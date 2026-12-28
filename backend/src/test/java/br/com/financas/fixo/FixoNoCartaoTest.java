package br.com.financas.fixo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.fatura.DiasDoCartao;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;

/** Fixo no cartão (RN02) e a situação no mês (FIX-03 e RN04). */
class FixoNoCartaoTest {

    private static final YearMonth MARCO = YearMonth.of(2027, 3);
    private static final YearMonth ABRIL = YearMonth.of(2027, 4);

    private static CalendarioDoFixo noCartao(int dia, int fechamento, int vencimento) {
        return new CalendarioDoFixo(dia, YearMonth.of(2026, 12), null, new DiasDoCartao(fechamento, vencimento));
    }

    @Test
    void contaNoMesDaFatura() {
        var fixo = noCartao(10, 5, 12);
        assertThat(fixo.datasQueContamEm(ABRIL)).containsExactly(LocalDate.of(2027, 3, 10));
        assertThat(fixo.faturaVenceEm(LocalDate.of(2027, 3, 10))).isEqualTo(LocalDate.of(2027, 4, 12));
    }

    @Test
    void defasagemDeDoisMesesNaViradaDoAno() {
        var fixo = noCartao(28, 28, 5);
        assertThat(fixo.datasQueContamEm(YearMonth.of(2027, 2))).containsExactly(LocalDate.of(2026, 12, 28));
        assertThat(fixo.datasQueContamEm(YearMonth.of(2027, 1))).isEmpty();
    }

    /** O fechamento ajustado a fevereiro empurra uma ocorrência: março fica sem, abril recebe duas. */
    @Test
    void fevereiroPodeJuntarDuasOcorrenciasNaMesmaFatura() {
        var fixo = noCartao(30, 31, 10);
        assertThat(fixo.datasQueContamEm(MARCO)).isEmpty();
        assertThat(fixo.datasQueContamEm(ABRIL))
                .containsExactly(LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 30));
    }

    @Test
    void situacaoDaOcorrenciaGeradaNoMes() {
        var comum = new CalendarioDoFixo(10, MARCO, MARCO, null);
        assertThat(comum.situacao(MARCO, m -> false)).isEqualTo(SituacaoNoMes.CONTA);
        assertThat(comum.situacao(MARCO, MARCO::equals)).isEqualTo(SituacaoNoMes.TROCADO);
        assertThat(comum.situacao(ABRIL, m -> true)).isEqualTo(SituacaoNoMes.FORA_DO_PERIODO);

        var cartao = noCartao(10, 5, 12);
        assertThat(cartao.situacao(MARCO, MARCO::equals)).isEqualTo(SituacaoNoMes.FATURA_SEGUINTE);
        // vale o mês em que conta: o lançamento de abril é que troca
        assertThat(cartao.situacao(MARCO, ABRIL::equals)).isEqualTo(SituacaoNoMes.TROCADO);
    }
}
