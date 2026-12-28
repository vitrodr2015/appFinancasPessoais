package br.com.financas.lancamento;

import static br.com.financas.categoria.TipoCategoria.DESPESA;
import static br.com.financas.categoria.TipoCategoria.GUARDAR;
import static br.com.financas.categoria.TipoCategoria.RECEITA;
import static br.com.financas.categoria.TipoCategoria.RETIRAR;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.categoria.TipoCategoria;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** RN07 (reserva) e RN08 (saldo após a reserva). */
class RegrasRN07eRN08Test {

    private record Item(TipoCategoria tipo, BigDecimal valor) implements Movimento {
    }

    private static Item item(TipoCategoria tipo, String valor) {
        return new Item(tipo, new BigDecimal(valor));
    }

    @Test
    void rn07GuardarAumentaAReservaEMantemDespesasEReceitas() {
        var antes = ResumoDoMes.de(List.of(item(DESPESA, "3200")));
        var depois = ResumoDoMes.de(List.of(item(DESPESA, "3200"), item(GUARDAR, "500")));
        assertThat(antes.reservaDoMes()).isEqualTo("0.00");
        assertThat(depois.reservaDoMes()).isEqualTo("500.00");
        assertThat(depois.despesas()).isEqualTo(antes.despesas()).isEqualTo("3200.00");
        assertThat(depois.receitas()).isEqualTo("0.00");
    }

    @Test
    void rn07RetirarDiminuiAReservaEPodeDeixaLaNegativa() {
        var r = ResumoDoMes.de(List.of(item(GUARDAR, "100"), item(RETIRAR, "300")));
        assertThat(r.reservaDoMes()).isEqualTo("-200.00");
        assertThat(r.saldo()).isEqualTo("200.00");
        assertThat(r.receitas()).isEqualTo("0.00");
        assertThat(r.despesas()).isEqualTo("0.00");
    }

    @Test
    void rn08ExemploDoDocumento() {
        var r = ResumoDoMes.de(List.of(item(RECEITA, "5000"), item(DESPESA, "3200"), item(GUARDAR, "500"),
                item(RETIRAR, "100")));
        assertThat(r.receitas()).isEqualTo("5000.00");
        assertThat(r.despesas()).isEqualTo("3200.00");
        assertThat(r.guardado()).isEqualTo("500.00");
        assertThat(r.retirado()).isEqualTo("100.00");
        assertThat(r.reservaDoMes()).isEqualTo("400.00");
        assertThat(r.saldo()).isEqualTo("1400.00");
    }

    @Test
    void mesVazioSomaZeroEOsCentavosSaoExatos() {
        assertThat(ResumoDoMes.de(List.of()).saldo()).isEqualTo("0.00");
        var r = ResumoDoMes.de(List.of(item(DESPESA, "0.10"), item(DESPESA, "0.20")));
        assertThat(r.despesas()).isEqualTo("0.30");
        assertThat(r.saldo()).isEqualTo("-0.30");
    }
}
