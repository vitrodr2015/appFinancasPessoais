package br.com.financas.fixo;

import br.com.financas.fatura.DiasDoCartao;
import br.com.financas.fatura.RegraDeFatura;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * Quando um fixo acontece. Há uma ocorrência por mês do início ao fim (sem fim, para sempre); no cartão,
 * cada uma conta no mês em que a fatura dela vence (RN02). {@code fim} e {@code cartao} podem ser nulos.
 */
record CalendarioDoFixo(int dia, YearMonth inicio, YearMonth fim, DiasDoCartao cartao) {

    boolean vigente(YearMonth mes) {
        return !mes.isBefore(inicio) && (fim == null || !mes.isAfter(fim));
    }

    /** RN03: dia que não existe no mês vale como o último. */
    LocalDate dataEm(YearMonth mes) {
        return RegraDeFatura.noDia(mes, dia);
    }

    /** {@code null} fora do cartão. */
    LocalDate faturaVenceEm(LocalDate data) {
        return cartao == null ? null : RegraDeFatura.vencimento(data, cartao.fechamento(), cartao.vencimento());
    }

    YearMonth contaEm(LocalDate data) {
        return YearMonth.from(cartao == null ? data : faturaVenceEm(data));
    }

    /** As ocorrências que contam no mês. No cartão pode não haver nenhuma, ou haver duas. */
    List<LocalDate> datasQueContamEm(YearMonth mes) {
        return IntStream.iterate(RegraDeFatura.MESES_DE_DEFASAGEM, atras -> atras >= 0, atras -> atras - 1)
                .mapToObj(mes::minusMonths)
                .filter(this::vigente)
                .map(this::dataEm)
                .filter(data -> contaEm(data).equals(mes))
                .toList();
    }

    /** FIX-03: a ocorrência gerada em {@code mes}. {@code trocadoEm} diz se há lançamento no lugar dela. */
    SituacaoNoMes situacao(YearMonth mes, Predicate<YearMonth> trocadoEm) {
        if (!vigente(mes)) {
            return SituacaoNoMes.FORA_DO_PERIODO;
        }
        YearMonth conta = contaEm(dataEm(mes));
        if (trocadoEm.test(conta)) {
            return SituacaoNoMes.TROCADO;
        }
        return conta.equals(mes) ? SituacaoNoMes.CONTA : SituacaoNoMes.FATURA_SEGUINTE;
    }
}
