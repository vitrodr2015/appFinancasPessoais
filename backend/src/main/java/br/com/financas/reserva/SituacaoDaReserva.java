package br.com.financas.reserva;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/**
 * CON-04: a reserva no mês selecionado. {@code null} é o que não dá para calcular: sem média não há meta; sem
 * aporte, a falta não tem prazo.
 */
public record SituacaoDaReserva(BigDecimal meta, BigDecimal guardado, BigDecimal falta, Long mesesParaCompletar,
        YearMonth previsao, BigDecimal cobertura) {

    private static final YearMonth ULTIMO = YearMonth.of(9999, 12);

    public static SituacaoDaReserva de(MediaDeDespesas media, int desejados, BigDecimal guardado, BigDecimal aporte,
            YearMonth mes) {
        BigDecimal meta = media.meta(desejados).orElse(null);
        if (meta == null) {
            return new SituacaoDaReserva(null, guardado, null, null, null, null);
        }
        BigDecimal falta = meta.subtract(guardado).max(BigDecimal.ZERO).setScale(2);
        Long meses = falta.signum() == 0 ? Long.valueOf(0)
                : aporte.signum() > 0 ? falta.divide(aporte, 0, RoundingMode.CEILING).longValueExact() : null;
        // um prazo de milênios não vira data
        YearMonth previsao = meses == null || meses > mes.until(ULTIMO, ChronoUnit.MONTHS)
                ? null
                : mes.plusMonths(meses);
        BigDecimal cobertura = guardado.multiply(BigDecimal.valueOf(media.meses()))
                .divide(media.soma(), 1, RoundingMode.HALF_UP);
        return new SituacaoDaReserva(meta, guardado, falta, meses, previsao, cobertura);
    }
}
