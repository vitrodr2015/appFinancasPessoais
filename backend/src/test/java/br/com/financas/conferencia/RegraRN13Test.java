package br.com.financas.conferencia;

import static br.com.financas.conferencia.EstadoDaCategoria.ATENCAO;
import static br.com.financas.conferencia.EstadoDaCategoria.DENTRO;
import static br.com.financas.conferencia.EstadoDaCategoria.ESTOUROU;
import static br.com.financas.conferencia.EstadoDaCategoria.SEM_META;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** RN13: estado da categoria. */
class RegraRN13Test {

    private static EstadoDaCategoria estado(String realizado, String meta, int limite) {
        return EstadoDaCategoria.de(new BigDecimal(realizado), new BigDecimal(meta), limite);
    }

    @Test
    void exemploDoDocumento() {
        assertThat(estado("850", "1000", 85)).isEqualTo(DENTRO);
        assertThat(estado("851", "1000", 85)).isEqualTo(ATENCAO);
        assertThat(estado("1000", "1000", 85)).isEqualTo(ATENCAO);
        assertThat(estado("1001", "1000", 85)).isEqualTo(ESTOUROU);
    }

    @Test
    void comparaValoresExatos() {
        assertThat(estado("850.01", "1000", 85)).isEqualTo(ATENCAO);
        assertThat(estado("1000.01", "1000", 85)).isEqualTo(ESTOUROU);
    }

    @Test
    void metaZero() {
        assertThat(estado("0.01", "0", 85)).isEqualTo(ESTOUROU);
        assertThat(estado("0", "0", 85)).isEqualTo(SEM_META);
    }

    @Test
    void oLimiteConfiguradoMudaOEstado() {
        assertThat(estado("501", "1000", 50)).isEqualTo(ATENCAO);
        assertThat(estado("500", "1000", 50)).isEqualTo(DENTRO);
        assertThat(estado("1000", "1000", 100)).isEqualTo(DENTRO);
    }

    @Test
    void percentualDoRealizadoSobreAMeta() {
        assertThat(EstadoDaCategoria.percentual(new BigDecimal("851"), new BigDecimal("1000")))
                .isEqualTo(new BigDecimal("85.1"));
        assertThat(EstadoDaCategoria.percentual(new BigDecimal("10"), new BigDecimal("0"))).isNull();
    }
}
