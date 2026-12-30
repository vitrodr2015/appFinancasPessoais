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

    /** Quanto da meta já foi atingido: cheia quando passa, vazia quando é negativo. Meta zero com valor é cheia. */
    public static BigDecimal barraDaMeta(BigDecimal valor, BigDecimal meta) {
        if (valor.signum() <= 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return meta.signum() == 0 ? CEM.setScale(1) : barra(valor, meta);
    }
}
