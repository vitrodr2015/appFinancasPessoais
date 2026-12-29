package br.com.financas.comum;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Percentuais com uma casa e as proporções que a tela usa para desenhar barras. */
public final class Percentual {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private Percentual() {
    }

    /** {@code null} quando o todo é zero. */
    public static BigDecimal de(BigDecimal parte, BigDecimal todo) {
        return todo.signum() == 0 ? null : parte.multiply(CEM).divide(todo, 1, RoundingMode.HALF_UP);
    }

    /** Comprimento da barra, de 0 a 100: o tamanho do valor, sem o sinal, em relação ao maior. */
    public static BigDecimal barra(BigDecimal valor, BigDecimal maior) {
        BigDecimal percentual = de(valor.abs(), maior.abs());
        return percentual == null ? BigDecimal.ZERO.setScale(1) : percentual.min(CEM.setScale(1));
    }
}
