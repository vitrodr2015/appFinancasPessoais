package br.com.financas.relatorio;

import br.com.financas.categoria.Natureza;
import br.com.financas.comum.Nomes;
import br.com.financas.comum.Percentual;
import br.com.financas.lancamento.LancamentoDto;
import br.com.financas.lancamento.LancamentoService;
import br.com.financas.lancamento.ResumoDoMes;
import br.com.financas.meta.LinhaDeMeta;
import br.com.financas.meta.Orcamento;
import br.com.financas.meta.OrcamentoService;
import br.com.financas.reserva.PlanoReservaService;
import br.com.financas.reserva.SaldoDaReserva;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** REL-02 a REL-05, a partir dos 12 orçamentos do ano. */
@Service
class RelatorioService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final OrcamentoService orcamentos;
    private final LancamentoService lancamentos;
    private final PlanoReservaService planos;

    RelatorioService(OrcamentoService orcamentos, LancamentoService lancamentos, PlanoReservaService planos) {
        this.orcamentos = orcamentos;
        this.lancamentos = lancamentos;
        this.planos = planos;
    }

    @Transactional(readOnly = true)
    RelatorioAnual doAno(Long usuarioId, int ano) {
        List<Orcamento> doAno = orcamentos.doAno(usuarioId, ano);
        BigDecimal jaGuardado = planos.consultar(usuarioId).getJaGuardado();
        // uma busca só, com os anos anteriores, que entram no saldo da reserva
        List<LancamentoDto> daReserva = lancamentos.daReservaAte(usuarioId, YearMonth.of(ano, 12));
        List<BigDecimal> saldos = doAno.stream()
                .map(o -> SaldoDaReserva.em(jaGuardado, daReserva, o.mes()))
                .toList();

        List<ResumoDoMes> resumos = doAno.stream().map(Orcamento::resumo).toList();
        ResumoDoMes total = ResumoDoMes.somar(resumos);
        List<RelatorioAnual.Categoria> categorias = categorias(doAno);
        return new RelatorioAnual(ano, meses(doAno, saldos),
                new RelatorioAnual.Total(total.receitas(), total.despesas(), total.saldo(), total.reservaDoMes(),
                        PercentualPoupado.de(total.reservaDoMes(), total.receitas()), saldos.getLast()),
                categorias, porNatureza(categorias));
    }

    private static List<RelatorioAnual.Mes> meses(List<Orcamento> doAno, List<BigDecimal> saldos) {
        BigDecimal maiorMovimento = doAno.stream()
                .map(o -> o.resumo().receitas().max(o.resumo().despesas()))
                .reduce(ZERO, BigDecimal::max);
        BigDecimal maiorSaldo = saldos.stream().map(BigDecimal::abs).reduce(ZERO, BigDecimal::max);
        return IntStream.range(0, doAno.size())
                .mapToObj(i -> {
                    ResumoDoMes r = doAno.get(i).resumo();
                    return new RelatorioAnual.Mes(doAno.get(i).mes().toString(), r.receitas(), r.despesas(),
                            r.saldo(), r.reservaDoMes(), PercentualPoupado.de(r.reservaDoMes(), r.receitas()),
                            saldos.get(i), Percentual.barra(r.receitas(), maiorMovimento),
                            Percentual.barra(r.despesas(), maiorMovimento),
                            Percentual.barra(saldos.get(i), maiorSaldo));
                })
                .toList();
    }

    /** Cada categoria que apareceu em algum mês, com meta e realizado somados. */
    private static List<RelatorioAnual.Categoria> categorias(List<Orcamento> doAno) {
        return doAno.stream()
                .flatMap(o -> o.linhas().stream())
                .collect(Collectors.groupingBy(l -> l.categoria().getId()))
                .values().stream()
                .map(linhas -> {
                    var categoria = linhas.getFirst().categoria();
                    BigDecimal meta = somar(linhas, LinhaDeMeta::meta);
                    BigDecimal realizado = somar(linhas, LinhaDeMeta::realizado);
                    return new RelatorioAnual.Categoria(categoria.getId(), categoria.getNome(),
                            categoria.getNatureza(), meta, realizado, meta.subtract(realizado));
                })
                .sorted(Comparator.comparing((RelatorioAnual.Categoria c) -> Nomes.comparavel(c.categoria())))
                .toList();
    }

    private static List<RelatorioAnual.PorNatureza> porNatureza(List<RelatorioAnual.Categoria> categorias) {
        return Arrays.stream(Natureza.values())
                .map(natureza -> {
                    var dela = categorias.stream().filter(c -> c.natureza() == natureza).toList();
                    BigDecimal meta = somar(dela, RelatorioAnual.Categoria::meta);
                    BigDecimal realizado = somar(dela, RelatorioAnual.Categoria::realizado);
                    return new RelatorioAnual.PorNatureza(natureza, meta, realizado, meta.subtract(realizado));
                })
                .toList();
    }

    private static <T> BigDecimal somar(List<T> linhas, Function<T, BigDecimal> campo) {
        return linhas.stream().map(campo).reduce(ZERO, BigDecimal::add);
    }
}
