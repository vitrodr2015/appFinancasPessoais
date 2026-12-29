package br.com.financas.meta;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** RN09: renda das metas. */
class RegraRN09Test {

    private static final BigDecimal INFORMADA = new BigDecimal("4500.00");

    @Test
    void salarioFixoValeMaisQueARendaInformada() {
        assertThat(RendaDasMetas.de(List.of(new BigDecimal("5000.00")), INFORMADA)).isEqualByComparingTo("5000");
    }

    @Test
    void somaAsReceitasFixas() {
        assertThat(RendaDasMetas.de(List.of(new BigDecimal("5000.00"), new BigDecimal("0.10")), INFORMADA))
                .isEqualByComparingTo("5000.10");
    }

    @Test
    void semReceitaFixaUsaAInformada() {
        assertThat(RendaDasMetas.de(List.of(), INFORMADA)).isEqualByComparingTo("4500");
    }
}
