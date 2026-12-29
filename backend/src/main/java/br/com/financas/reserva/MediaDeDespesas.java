package br.com.financas.reserva;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * RN12: a média de despesa dos 3 meses anteriores ao selecionado. Só entram os meses com despesa. Guarda a soma
 * e a quantidade, para as contas seguintes usarem a média exata e arredondarem uma vez só.
 */
public record MediaDeDespesas(BigDecimal soma, int meses) {

    private static final int ANTERIORES = 3;

    /** Do mais antigo ao mais novo. */
    public static List<YearMonth> mesesAnteriores(YearMonth mes) {
        return IntStream.iterate(ANTERIORES, atras -> atras > 0, atras -> atras - 1)
                .mapToObj(mes::minusMonths)
                .toList();
    }

    /** Recebe o total de despesas de cada um dos meses anteriores. */
    public static MediaDeDespesas de(List<BigDecimal> despesas) {
        List<BigDecimal> comDespesa = despesas.stream().filter(d -> d.signum() > 0).toList();
        return new MediaDeDespesas(comDespesa.stream().reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add),
                comDespesa.size());
    }

    public Optional<BigDecimal> valor() {
        return vezes(BigDecimal.ONE);
    }

    /** Meses desejados × média. */
    public Optional<BigDecimal> meta(int desejados) {
        return vezes(BigDecimal.valueOf(desejados));
    }

    private Optional<BigDecimal> vezes(BigDecimal fator) {
        return meses == 0
                ? Optional.empty()
                : Optional.of(soma.multiply(fator).divide(BigDecimal.valueOf(meses), 2, RoundingMode.HALF_UP));
    }
}
