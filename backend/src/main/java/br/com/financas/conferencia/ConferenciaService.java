package br.com.financas.conferencia;

import br.com.financas.categoria.Natureza;
import br.com.financas.categoria.TipoCategoria;
import br.com.financas.comum.Percentual;
import br.com.financas.configuracao.ConfiguracaoService;
import br.com.financas.lancamento.ItemDoMes;
import br.com.financas.lancamento.LancamentoService;
import br.com.financas.lancamento.ResumoDoMes;
import br.com.financas.mes.MontadorDoMes;
import br.com.financas.meta.LinhaDeMeta;
import br.com.financas.meta.Orcamento;
import br.com.financas.meta.OrcamentoService;
import br.com.financas.reserva.MediaDeDespesas;
import br.com.financas.reserva.PlanoReserva;
import br.com.financas.reserva.PlanoReservaService;
import br.com.financas.reserva.SaldoDaReserva;
import br.com.financas.reserva.SituacaoDaReserva;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CON-01 a CON-05, a partir do orçamento do mês e dos 3 meses anteriores. */
@Service
public class ConferenciaService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final OrcamentoService orcamentos;
    private final MontadorDoMes montador;
    private final PlanoReservaService planos;
    private final LancamentoService lancamentos;
    private final ConfiguracaoService configuracoes;

    ConferenciaService(OrcamentoService orcamentos, MontadorDoMes montador, PlanoReservaService planos,
            LancamentoService lancamentos, ConfiguracaoService configuracoes) {
        this.orcamentos = orcamentos;
        this.montador = montador;
        this.planos = planos;
        this.lancamentos = lancamentos;
        this.configuracoes = configuracoes;
    }

    @Transactional(readOnly = true)
    public Conferencia doMes(Long usuarioId, YearMonth mes) {
        Orcamento orcamento = orcamentos.doMes(usuarioId, mes);
        List<List<ItemDoMes>> anteriores = MediaDeDespesas.mesesAnteriores(mes).stream()
                .map(anterior -> montador.montar(usuarioId, anterior).itens())
                .toList();
        MediaDeDespesas media = MediaDeDespesas.de(anteriores.stream()
                .map(itens -> ResumoDoMes.de(itens).despesas())
                .toList());
        int limite = configuracoes.consultar(usuarioId).getLimiteAtencao();

        Fechamento fechamento = Fechamento.de(orcamento.renda(), orcamento.aporte(), orcamento.totalDasMetas(),
                orcamento.linhas().stream().filter(LinhaDeMeta::editada).count(),
                orcamento.linhas().stream().anyMatch(l -> l.categoria().isAtiva() && l.categoria().getPeso() > 0));
        List<Conferencia.Categoria> categorias = orcamento.linhas().stream()
                .map(linha -> categoria(linha, media, anteriores, limite))
                .toList();
        return new Conferencia(mes.toString(), fechamento, categorias, reserva(usuarioId, orcamento, media),
                porNatureza(orcamento.linhas()));
    }

    /** A média usa os mesmos meses da reserva (RN12), mesmo que a categoria não tenha gasto em algum. */
    private static Conferencia.Categoria categoria(LinhaDeMeta linha, MediaDeDespesas media,
            List<List<ItemDoMes>> anteriores, int limite) {
        Long id = linha.categoria().getId();
        BigDecimal soma = anteriores.stream()
                .flatMap(List::stream)
                .filter(i -> i.tipo() == TipoCategoria.DESPESA && i.categoriaId().equals(id))
                .map(ItemDoMes::valor)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal mediaDaCategoria = media.meses() == 0
                ? null
                : soma.divide(BigDecimal.valueOf(media.meses()), 2, RoundingMode.HALF_UP);
        return new Conferencia.Categoria(id, linha.categoria().getNome(), linha.categoria().getNatureza(),
                linha.categoria().isAtiva(), linha.meta(), mediaDaCategoria, linha.realizado(),
                EstadoDaCategoria.percentual(linha.realizado(), linha.meta()),
                EstadoDaCategoria.de(linha.realizado(), linha.meta(), limite), linha.parcelas(),
                linha.meta().subtract(linha.parcelas()), Percentual.barraDaMeta(linha.realizado(), linha.meta()));
    }

    private Conferencia.Reserva reserva(Long usuarioId, Orcamento orcamento, MediaDeDespesas media) {
        PlanoReserva plano = planos.consultar(usuarioId);
        BigDecimal guardado = SaldoDaReserva.em(plano.getJaGuardado(),
                lancamentos.daReservaAte(usuarioId, orcamento.mes()), orcamento.mes());
        SituacaoDaReserva s = SituacaoDaReserva.de(media, plano.getMesesDesejados(), guardado, orcamento.aporte(),
                orcamento.mes());
        return new Conferencia.Reserva(media.valor().orElse(null), plano.getMesesDesejados(), s.meta(), s.guardado(),
                s.falta(), s.mesesParaCompletar(), s.previsao() == null ? null : s.previsao().toString(),
                s.cobertura());
    }

    private static List<Conferencia.PorNatureza> porNatureza(List<LinhaDeMeta> linhas) {
        return Arrays.stream(Natureza.values())
                .map(natureza -> {
                    List<LinhaDeMeta> dela = linhas.stream()
                            .filter(l -> l.categoria().getNatureza() == natureza)
                            .toList();
                    BigDecimal meta = somar(dela, LinhaDeMeta::meta);
                    BigDecimal realizado = somar(dela, LinhaDeMeta::realizado);
                    return new Conferencia.PorNatureza(natureza, meta, realizado, meta.subtract(realizado));
                })
                .toList();
    }

    private static BigDecimal somar(List<LinhaDeMeta> linhas, Function<LinhaDeMeta, BigDecimal> campo) {
        return linhas.stream().map(campo).reduce(ZERO, BigDecimal::add);
    }
}
