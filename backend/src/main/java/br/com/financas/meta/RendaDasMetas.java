package br.com.financas.meta;

import java.math.BigDecimal;
import java.util.List;

/** RN09: a soma das receitas fixas do mês; sem nenhuma, a renda informada. */
final class RendaDasMetas {

    private RendaDasMetas() {
    }

    static BigDecimal de(List<BigDecimal> receitasFixas, BigDecimal informada) {
        return receitasFixas.isEmpty()
                ? informada
                : receitasFixas.stream().reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
