package br.com.financas.reserva;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** RN10: quanto se planeja guardar no mês. */
public final class AportePlanejado {

    private AportePlanejado() {
    }

    /**
     * {@code aporte} é o valor fixo ou o percentual, conforme o tipo. {@code comprometido} são as despesas fixas
     * e as parcelas do mês, usadas só em "contas primeiro".
     */
    public static BigDecimal de(TipoAporte tipo, ModoReserva modo, BigDecimal aporte, BigDecimal renda,
            BigDecimal comprometido) {
        if (tipo == TipoAporte.VALOR_FIXO) {
            return aporte.setScale(2);
        }
        BigDecimal base = modo == ModoReserva.RESERVA_PRIMEIRO
                ? renda
                : renda.subtract(comprometido).max(BigDecimal.ZERO);
        return base.multiply(aporte).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }
}
