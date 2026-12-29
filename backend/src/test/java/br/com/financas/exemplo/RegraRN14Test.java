package br.com.financas.exemplo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.categoria.TipoCategoria;
import br.com.financas.lancamento.LancamentoDto;
import br.com.financas.lancamento.ResumoDoMes;
import br.com.financas.lancamento.Substituicao;
import br.com.financas.lancamento.Totais;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

/** RN14: registros de exemplo não entram em nenhum cálculo. */
class RegraRN14Test {

    private static LancamentoDto lancamento(String descricao, TipoCategoria tipo, String valor, boolean exemplo) {
        return new LancamentoDto(1L, LocalDate.of(2027, 3, 1), descricao, 1L, "Categoria", 2L, "Forma", tipo,
                new BigDecimal(valor), null, null, YearMonth.of(2027, 3), exemplo);
    }

    private static final List<LancamentoDto> EXEMPLOS = List.of(
            lancamento("Salário", TipoCategoria.RECEITA, "5000.00", true),
            lancamento("Mercado", TipoCategoria.DESPESA, "600.00", true),
            lancamento("Reserva", TipoCategoria.GUARDAR, "500.00", true),
            lancamento("Saque", TipoCategoria.RETIRAR, "50.00", true));

    @Test
    void usuarioNovoComExemplosVeTodosOsTotaisEmZero() {
        ResumoDoMes r = ResumoDoMes.de(EXEMPLOS);

        assertThat(List.of(r.receitas(), r.despesas(), r.guardado(), r.retirado(), r.reservaDoMes(), r.saldo()))
                .allSatisfy(total -> assertThat(total).hasToString("0.00"));
        assertThat(Totais.porCategoria(EXEMPLOS)).isEmpty();
        assertThat(Totais.porForma(EXEMPLOS)).isEmpty();
    }

    @Test
    void exemplosNaoMudamAContaDosRegistrosReais() {
        var real = lancamento("Feira", TipoCategoria.DESPESA, "10.00", false);

        ResumoDoMes r = ResumoDoMes.de(java.util.stream.Stream.concat(EXEMPLOS.stream(),
                java.util.stream.Stream.of(real)).toList());

        assertThat(r.despesas()).hasToString("10.00");
        assertThat(r.saldo()).hasToString("-10.00");
    }

    @Test
    void lancamentoDeExemploNaoTrocaFixoNemParcela() {
        var substituicao = Substituicao.pelos(EXEMPLOS);

        assertThat(substituicao.troca("Mercado")).isFalse();
        assertThat(substituicao.troca("Salário")).isFalse();
    }
}
