package br.com.financas.mes;

import br.com.financas.comum.Nomes;
import br.com.financas.fixo.FixoService;
import br.com.financas.lancamento.ItemAutomatico;
import br.com.financas.lancamento.LancamentoDto;
import br.com.financas.lancamento.LancamentoService;
import br.com.financas.lancamento.Substituicao;
import br.com.financas.parcelamento.ParcelamentoService;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * "Como o mês é montado", em um só lugar: os lançamentos que contam no mês, mais os fixos vigentes e as
 * parcelas do mês que não foram trocados por lançamento (RN04 e RN05). Calculado a cada consulta.
 */
@Service
public class MontadorDoMes {

    private final LancamentoService lancamentos;
    private final FixoService fixos;
    private final ParcelamentoService parcelamentos;

    MontadorDoMes(LancamentoService lancamentos, FixoService fixos, ParcelamentoService parcelamentos) {
        this.lancamentos = lancamentos;
        this.fixos = fixos;
        this.parcelamentos = parcelamentos;
    }

    @Transactional(readOnly = true)
    public MesMontado montar(Long usuarioId, YearMonth mes) {
        Map<Boolean, List<LancamentoDto>> lancados = lancamentos.doMes(usuarioId, mes).stream()
                .collect(Collectors.partitioningBy(LancamentoDto::exemplo));
        Map<Boolean, List<ItemAutomatico>> gerados = Stream
                .concat(fixos.ocorrenciasDoMes(usuarioId, mes).stream(),
                        parcelamentos.parcelasDoMes(usuarioId, mes).stream())
                .sorted(Comparator.comparing(ItemAutomatico::data)
                        .thenComparing(item -> Nomes.comparavel(item.descricao())))
                .collect(Collectors.partitioningBy(ItemAutomatico::exemplo));
        List<LancamentoDto> doUsuario = lancados.get(false);
        Substituicao substituicao = Substituicao.pelos(doUsuario);
        List<ItemAutomatico> automaticos = gerados.get(false).stream()
                .filter(item -> !substituicao.troca(item.descricao()))
                .toList();
        return new MesMontado(doUsuario, automaticos, compromissos(doUsuario, gerados.get(false), automaticos),
                lancados.get(true), gerados.get(true));
    }

    /** Os não trocados, mais os lançamentos que trocaram algum item, cada um contado uma vez só. */
    private static List<Compromisso> compromissos(List<LancamentoDto> lancados, List<ItemAutomatico> gerados,
            List<ItemAutomatico> automaticos) {
        Substituicao parcelas = nomes(gerados, ItemAutomatico.Origem.PARCELA);
        Substituicao mensais = nomes(gerados, ItemAutomatico.Origem.FIXO);
        Stream<Compromisso> trocados = lancados.stream()
                .filter(l -> parcelas.troca(l.descricao()) || mensais.troca(l.descricao()))
                .map(l -> new Compromisso(
                        parcelas.troca(l.descricao()) ? ItemAutomatico.Origem.PARCELA : ItemAutomatico.Origem.FIXO, l));
        return Stream.concat(automaticos.stream().map(i -> new Compromisso(i.origem(), i)), trocados).toList();
    }

    private static Substituicao nomes(List<ItemAutomatico> itens, ItemAutomatico.Origem origem) {
        return new Substituicao(itens.stream().filter(i -> i.origem() == origem).map(ItemAutomatico::descricao)
                .toList());
    }
}
