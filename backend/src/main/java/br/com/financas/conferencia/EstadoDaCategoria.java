package br.com.financas.conferencia;

import br.com.financas.comum.Percentual;
import java.math.BigDecimal;

/** RN13. As comparações usam os valores exatos, sem passar pelo percentual arredondado. */
public enum EstadoDaCategoria {
    DENTRO, ATENCAO, ESTOUROU, SEM_META;

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    public static EstadoDaCategoria de(BigDecimal realizado, BigDecimal meta, int limite) {
        if (meta.signum() == 0) {
            return realizado.signum() > 0 ? ESTOUROU : SEM_META;
        }
        if (realizado.compareTo(meta) > 0) {
            return ESTOUROU;
        }
        boolean acimaDoLimite = realizado.multiply(CEM).compareTo(meta.multiply(BigDecimal.valueOf(limite))) > 0;
        return acimaDoLimite ? ATENCAO : DENTRO;
    }

    /** Uma casa. Meta zero não tem percentual. */
    static BigDecimal percentual(BigDecimal realizado, BigDecimal meta) {
        return Percentual.de(realizado, meta);
    }

}
