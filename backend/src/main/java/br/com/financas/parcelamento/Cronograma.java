package br.com.financas.parcelamento;

import br.com.financas.fatura.DiasDoCartao;
import br.com.financas.fatura.RegraDeFatura;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * As parcelas de um contrato, numeradas de 1 à quantidade. Nada daqui é gravado.
 *
 * <p>RN16: no cartão, {@code data} é a da compra, a 1ª parcela vence conforme RN02 e as seguintes mês a mês
 * no dia de vencimento do cartão. Fora dele ({@code cartao} nulo), {@code data} é o 1º vencimento. Dia que
 * não existe no mês vale como o último. Parcela conta no mês do vencimento.
 */
record Cronograma(LocalDate data, int quantidade, int jaPagas, BigDecimal valor, DiasDoCartao cartao) {

    LocalDate vencimento(int numero) {
        int dia = cartao == null ? data.getDayOfMonth() : cartao.vencimento();
        return RegraDeFatura.noDia(primeiroMes().plusMonths(numero - 1L), dia);
    }

    private YearMonth primeiroMes() {
        return YearMonth.from(cartao == null
                ? data
                : RegraDeFatura.vencimento(data, cartao.fechamento(), cartao.vencimento()));
    }

    OptionalInt parcelaNoMes(YearMonth mes) {
        long numero = primeiroMes().until(mes, ChronoUnit.MONTHS) + 1;
        return numero >= 1 && numero <= quantidade ? OptionalInt.of((int) numero) : OptionalInt.empty();
    }

    /** As já pagas são as primeiras. */
    boolean paga(int numero) {
        return numero <= jaPagas;
    }

    private boolean vencida(int numero, LocalDate hoje) {
        return vencimento(numero).isBefore(hoje);
    }

    /** RN06: vencida e não paga. A que vence hoje ainda não venceu. */
    boolean atrasada(int numero, LocalDate hoje) {
        return !paga(numero) && vencida(numero, hoje);
    }

    int vencidas(LocalDate hoje) {
        return (int) IntStream.rangeClosed(1, quantidade).filter(n -> vencida(n, hoje)).count();
    }

    int atrasadas(LocalDate hoje) {
        return (int) IntStream.rangeClosed(1, quantidade).filter(n -> atrasada(n, hoje)).count();
    }

    int restantes() {
        return quantidade - jaPagas;
    }

    /** RN16: parcelas não pagas × valor da parcela. */
    BigDecimal saldo() {
        return valor.multiply(BigDecimal.valueOf(restantes()));
    }

    OptionalInt proxima() {
        return restantes() == 0 ? OptionalInt.empty() : OptionalInt.of(jaPagas + 1);
    }

    /** O vencimento da última parcela. */
    LocalDate quitacao() {
        return vencimento(quantidade);
    }

    /** RN05: o nome pelo qual o lançamento reconhece a parcela. */
    static String descricao(String nome, int numero, int quantidade) {
        return nome + " " + numero + "/" + quantidade;
    }
}
