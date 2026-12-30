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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * VIS-03 a VIS-07: os números dos gráficos e indicadores, já prontos. Os campos {@code barra...} são o
 * comprimento de cada barra, de 0 a 100, para a tela não fazer conta.
 */
final class Graficos {

    static final int MESES = 12;
    /** Quantas categorias a amostra dos gastos mostra uma a uma. */
    static final int MAIORES = 3;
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
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barra,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal inicio,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal fatia) {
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

    /** {@code emDestaque}: as categorias com meta ou gasto, da mais urgente para a menos, para a amostra. */
    record Indicadores(MetaDeGastos metaDeGastos, Reserva reserva, List<Conferencia.Categoria> categorias,
            List<Conferencia.Categoria> emDestaque) {
    }

    /** As categorias além das maiores, somadas: na tela inicial viram uma linha e uma cor só. */
    record DemaisDespesas(int quantidade,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal total,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentual) {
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

    /**
     * Da maior para a menor. {@code inicio} e {@code fatia} são o trecho de cada uma na rosca, de 0 a 100: saem do
     * acumulado, para o arredondamento não deixar buraco.
     */
    static List<DespesaDaCategoria> despesasPorCategoria(List<ItemDoMes> itens, BigDecimal despesas) {
        List<Totais.PorCategoria> totais = Totais.porCategoria(itens).stream()
                .filter(t -> t.tipo() == TipoCategoria.DESPESA)
                .sorted(Comparator.comparing(Totais.PorCategoria::total).reversed())
                .toList();
        BigDecimal maior = totais.isEmpty() ? ZERO : totais.getFirst().total();
        List<DespesaDaCategoria> linhas = new ArrayList<>();
        BigDecimal acumulado = ZERO;
        for (Totais.PorCategoria t : totais) {
            BigDecimal inicio = Percentual.barra(acumulado, despesas);
            acumulado = acumulado.add(t.total());
            linhas.add(new DespesaDaCategoria(t.id(), t.nome(), t.total(), Percentual.de(t.total(), despesas),
                    Percentual.barra(t.total(), maior), inicio,
                    Percentual.barra(acumulado, despesas).subtract(inicio)));
        }
        return linhas;
    }

    /** {@code null} quando todas as categorias cabem na amostra. {@code categorias} vem da maior para a menor. */
    static DemaisDespesas demaisDespesas(List<DespesaDaCategoria> categorias, BigDecimal despesas) {
        if (categorias.size() <= MAIORES) {
            return null;
        }
        List<DespesaDaCategoria> demais = categorias.subList(MAIORES, categorias.size());
        BigDecimal total = demais.stream().map(DespesaDaCategoria::total).reduce(ZERO, BigDecimal::add);
        return new DemaisDespesas(demais.size(), total, Percentual.de(total, despesas));
    }

    static Indicadores indicadores(Conferencia conferencia, int limite) {
        BigDecimal meta = conferencia.categorias().stream().map(Conferencia.Categoria::meta)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal realizado = conferencia.categorias().stream().map(Conferencia.Categoria::realizado)
                .reduce(ZERO, BigDecimal::add);
        MetaDeGastos gastos = new MetaDeGastos(meta, realizado, Percentual.de(realizado, meta),
                EstadoDaCategoria.de(realizado, meta, limite), Percentual.barraDaMeta(realizado, meta));

        Conferencia.Reserva reserva = conferencia.reserva();
        BigDecimal percentual = reserva.meta() == null ? null : Percentual.de(reserva.guardado(), reserva.meta());
        BigDecimal barra = reserva.meta() == null
                ? BigDecimal.ZERO.setScale(1)
                : Percentual.barraDaMeta(reserva.guardado(), reserva.meta());

        return new Indicadores(gastos, new Reserva(reserva, percentual, barra), conferencia.categorias(),
                conferencia.categorias().stream()
                        .filter(c -> c.estado() != EstadoDaCategoria.SEM_META)
                        .sorted(Atencao.DA_MAIS_URGENTE)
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
}
