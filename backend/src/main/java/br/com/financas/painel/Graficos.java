package br.com.financas.painel;

import br.com.financas.categoria.Natureza;
import br.com.financas.categoria.TipoCategoria;
import br.com.financas.comum.Percentual;
import br.com.financas.conferencia.Conferencia;
import br.com.financas.conferencia.EstadoDaCategoria;
import br.com.financas.lancamento.ItemDoMes;
import br.com.financas.lancamento.ResumoDoMes;
import br.com.financas.lancamento.Totais;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * VIS-03 a VIS-07: os números dos gráficos e indicadores, já prontos. Os campos {@code barra...} são o
 * comprimento de cada barra, de 0 a 100, para a tela não fazer conta.
 */
final class Graficos {

    static final int MESES = 12;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    /** {@code percentual} é nulo quando o mês anterior foi zero. */
    record Variacao(
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valor,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentual) {

        static Variacao entre(BigDecimal anterior, BigDecimal atual) {
            BigDecimal valor = atual.subtract(anterior);
            return new Variacao(valor, Percentual.de(valor, anterior));
        }
    }

    record Comparacao(String mesAnterior, Variacao receitas, Variacao despesas) {
    }

    record MesDoHistorico(String mes,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal receitas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal despesas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barraReceitas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barraDespesas) {
    }

    record DespesaDaCategoria(Long categoriaId, String categoria,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal total,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentual,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barra) {
    }

    /** O total das metas das categorias e o total realizado nelas. */
    record MetaDeGastos(
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal meta,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal realizado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentual,
            EstadoDaCategoria estado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barra) {
    }

    record Reserva(@JsonUnwrapped Conferencia.Reserva dados,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentual,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barra) {
    }

    record Categoria(@JsonUnwrapped Conferencia.Categoria dados,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barra) {
    }

    record Indicadores(MetaDeGastos metaDeGastos, Reserva reserva, List<Categoria> categorias) {
    }

    record PorNatureza(Natureza natureza,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal meta,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal realizado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal diferenca,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barraMeta,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barraRealizado) {
    }

    private Graficos() {
    }

    /** {@code resumos} em ordem, do mês mais antigo até {@code ultimo}. */
    static List<MesDoHistorico> historico(YearMonth ultimo, List<ResumoDoMes> resumos) {
        BigDecimal maior = resumos.stream().map(r -> r.receitas().max(r.despesas())).reduce(ZERO, BigDecimal::max);
        return IntStream.range(0, resumos.size())
                .mapToObj(i -> {
                    ResumoDoMes r = resumos.get(i);
                    return new MesDoHistorico(ultimo.minusMonths(resumos.size() - 1L - i).toString(), r.receitas(),
                            r.despesas(), Percentual.barra(r.receitas(), maior),
                            Percentual.barra(r.despesas(), maior));
                })
                .toList();
    }

    /** Da maior para a menor. */
    static List<DespesaDaCategoria> despesasPorCategoria(List<ItemDoMes> itens, BigDecimal despesas) {
        List<Totais.PorCategoria> totais = Totais.porCategoria(itens).stream()
                .filter(t -> t.tipo() == TipoCategoria.DESPESA)
                .sorted(Comparator.comparing(Totais.PorCategoria::total).reversed())
                .toList();
        BigDecimal maior = totais.isEmpty() ? ZERO : totais.getFirst().total();
        return totais.stream()
                .map(t -> new DespesaDaCategoria(t.id(), t.nome(), t.total(), Percentual.de(t.total(), despesas),
                        Percentual.barra(t.total(), maior)))
                .toList();
    }

    static Indicadores indicadores(Conferencia conferencia, int limite) {
        BigDecimal meta = conferencia.categorias().stream().map(Conferencia.Categoria::meta)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal realizado = conferencia.categorias().stream().map(Conferencia.Categoria::realizado)
                .reduce(ZERO, BigDecimal::add);
        MetaDeGastos gastos = new MetaDeGastos(meta, realizado, Percentual.de(realizado, meta),
                EstadoDaCategoria.de(realizado, meta, limite), barraDaMeta(realizado, meta));

        Conferencia.Reserva reserva = conferencia.reserva();
        BigDecimal percentual = reserva.meta() == null ? null : Percentual.de(reserva.guardado(), reserva.meta());
        BigDecimal barra = reserva.meta() == null
                ? BigDecimal.ZERO.setScale(1)
                : barraDaMeta(reserva.guardado(), reserva.meta());

        return new Indicadores(gastos, new Reserva(reserva, percentual, barra), conferencia.categorias().stream()
                .map(c -> new Categoria(c, barraDaMeta(c.realizado(), c.meta())))
                .toList());
    }

    static List<PorNatureza> porNatureza(Conferencia conferencia) {
        BigDecimal maior = conferencia.natureza().stream().map(n -> n.meta().max(n.realizado()))
                .reduce(ZERO, BigDecimal::max);
        return conferencia.natureza().stream()
                .map(n -> new PorNatureza(n.natureza(), n.meta(), n.realizado(), n.diferenca(),
                        Percentual.barra(n.meta(), maior), Percentual.barra(n.realizado(), maior)))
                .toList();
    }

    /** Quanto da meta já foi atingido: cheia quando passa, vazia quando é negativo. Meta zero com valor é cheia. */
    private static BigDecimal barraDaMeta(BigDecimal valor, BigDecimal meta) {
        if (valor.signum() <= 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return meta.signum() == 0 ? BigDecimal.valueOf(1000, 1) : Percentual.barra(valor, meta);
    }
}
