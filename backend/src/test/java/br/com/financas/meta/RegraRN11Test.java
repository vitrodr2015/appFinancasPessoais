package br.com.financas.meta;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** RN11: meta sugerida. */
class RegraRN11Test {

    private static Map<String, BigDecimal> dividir(String disponivel, int... pesos) {
        Map<String, Integer> categorias = new LinkedHashMap<>();
        for (int i = 0; i < pesos.length; i++) {
            categorias.put("c" + i, pesos[i]);
        }
        return MetaSugerida.dividir(new BigDecimal(disponivel), categorias);
    }

    private static BigDecimal soma(Map<String, BigDecimal> metas) {
        return metas.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void exemploDoDocumento() {
        assertThat(dividir("4500", 4, 3, 2).values()).extracting(BigDecimal::toPlainString)
                .containsExactly("2000.00", "1500.00", "1000.00");
    }

    @Test
    void aSomaFechaNoDisponivel() {
        var metas = dividir("100", 1, 1, 1);
        assertThat(soma(metas)).isEqualByComparingTo("100");
        assertThat(metas.values()).extracting(BigDecimal::toPlainString).containsExactly("33.34", "33.33", "33.33");
        // o centavo vai para os maiores restos, não para os primeiros
        assertThat(dividir("0.04", 1, 3, 3).values()).extracting(BigDecimal::toPlainString)
                .containsExactly("0.00", "0.02", "0.02");
        assertThat(soma(dividir("9999999999999.99", 7, 11, 1000, 1))).isEqualByComparingTo("9999999999999.99");
    }

    @Test
    void pesoZeroOuSomaZeroDaMetaZero() {
        assertThat(dividir("100", 0, 1).values()).extracting(BigDecimal::toPlainString)
                .containsExactly("0.00", "100.00");
        assertThat(dividir("100", 0, 0).values()).extracting(BigDecimal::toPlainString)
                .containsExactly("0.00", "0.00");
        assertThat(dividir("100")).isEmpty();
    }

    @Test
    void disponivelNuncaENegativo() {
        assertThat(MetaSugerida.disponivel(new BigDecimal("5000"), new BigDecimal("500")))
                .isEqualByComparingTo("4500");
        assertThat(MetaSugerida.disponivel(new BigDecimal("500"), new BigDecimal("500.01")))
                .isEqualByComparingTo("0");
    }
}
