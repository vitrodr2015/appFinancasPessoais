package br.com.financas.meta;

import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.CategoriaService;
import br.com.financas.categoria.TipoCategoria;
import br.com.financas.lancamento.ItemAutomatico;
import br.com.financas.lancamento.ItemDoMes;
import br.com.financas.lancamento.ResumoDoMes;
import br.com.financas.mes.Compromisso;
import br.com.financas.mes.MesMontado;
import br.com.financas.mes.MontadorDoMes;
import br.com.financas.reserva.AportePlanejado;
import br.com.financas.reserva.PlanoReserva;
import br.com.financas.reserva.PlanoReservaService;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** RN09 a RN11: a renda, o valor a guardar e as metas de um mês, calculados a cada consulta. */
@Service
@Transactional(readOnly = true)
public class OrcamentoService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final MetaService metas;
    private final CategoriaService categorias;
    private final PlanoReservaService planos;
    private final MontadorDoMes montador;

    OrcamentoService(MetaService metas, CategoriaService categorias, PlanoReservaService planos,
            MontadorDoMes montador) {
        this.metas = metas;
        this.categorias = categorias;
        this.planos = planos;
        this.montador = montador;
    }

    public Orcamento doMes(Long usuarioId, YearMonth mes) {
        return calcular(usuarioId, mes, planos.consultar(usuarioId), categorias.listar(usuarioId));
    }

    /** Os 12 meses do ano (MET-06 e MET-07). */
    public List<Orcamento> doAno(Long usuarioId, int ano) {
        PlanoReserva plano = planos.consultar(usuarioId);
        List<Categoria> todas = categorias.listar(usuarioId);
        return IntStream.rangeClosed(1, 12)
                .mapToObj(mes -> calcular(usuarioId, YearMonth.of(ano, mes), plano, todas))
                .toList();
    }

    private Orcamento calcular(Long usuarioId, YearMonth mes, PlanoReserva plano, List<Categoria> todas) {
        MesMontado montado = montador.montar(usuarioId, mes);
        List<BigDecimal> receitasFixas = montado.compromissos().stream()
                .filter(c -> c.origem() == ItemAutomatico.Origem.FIXO && c.item().tipo() == TipoCategoria.RECEITA)
                .map(c -> c.item().valor())
                .toList();
        BigDecimal renda = RendaDasMetas.de(receitasFixas, plano.getRendaInformada());
        // RN10: despesas fixas e parcelas do mês
        BigDecimal comprometido = somar(montado, c -> true);
        BigDecimal aporte = AportePlanejado.de(plano.getTipoAporte(), plano.getModo(), plano.getAporte(), renda,
                comprometido);
        BigDecimal disponivel = MetaSugerida.disponivel(renda, aporte);

        List<Categoria> despesas = todas.stream()
                .filter(c -> c.getTipo() == TipoCategoria.DESPESA && !c.isExemplo()) // RN14
                .toList();
        Map<Long, Integer> pesos = new LinkedHashMap<>();
        despesas.stream().filter(Categoria::isAtiva).forEach(c -> pesos.put(c.getId(), c.getPeso()));
        Map<Long, BigDecimal> sugeridas = MetaSugerida.dividir(disponivel, pesos);
        Map<Long, BigDecimal> editadas = metas.editadas(usuarioId, mes);
        Map<Long, BigDecimal> parcelas = porCategoria(montado.compromissos().stream()
                .filter(c -> c.origem() == ItemAutomatico.Origem.PARCELA)
                .map(Compromisso::item));
        Map<Long, BigDecimal> realizado = porCategoria(montado.itens().stream());

        List<LinhaDeMeta> linhas = despesas.stream()
                // a desativada só aparece se tiver gasto ou meta editada
                .filter(c -> c.isAtiva() || editadas.containsKey(c.getId()) || realizado.containsKey(c.getId()))
                .map(c -> {
                    BigDecimal sugerida = sugeridas.getOrDefault(c.getId(), ZERO);
                    return new LinhaDeMeta(c, sugerida, editadas.getOrDefault(c.getId(), sugerida),
                            editadas.containsKey(c.getId()), parcelas.getOrDefault(c.getId(), ZERO),
                            realizado.getOrDefault(c.getId(), ZERO));
                })
                .toList();

        return new Orcamento(mes, renda, !receitasFixas.isEmpty(), aporte, disponivel,
                linhas.stream().map(LinhaDeMeta::meta).reduce(ZERO, BigDecimal::add),
                somar(montado, c -> c.origem() == ItemAutomatico.Origem.PARCELA), linhas,
                ResumoDoMes.de(montado.itens()));
    }

    /** Soma os compromissos de despesa que passam no filtro. */
    private static BigDecimal somar(MesMontado montado, Predicate<Compromisso> filtro) {
        return montado.compromissos().stream()
                .filter(c -> c.item().tipo() == TipoCategoria.DESPESA)
                .filter(filtro)
                .map(c -> c.item().valor())
                .reduce(ZERO, BigDecimal::add);
    }

    private static Map<Long, BigDecimal> porCategoria(Stream<ItemDoMes> itens) {
        return itens.filter(i -> i.tipo() == TipoCategoria.DESPESA)
                .collect(Collectors.toMap(ItemDoMes::categoriaId, ItemDoMes::valor, BigDecimal::add));
    }
}
