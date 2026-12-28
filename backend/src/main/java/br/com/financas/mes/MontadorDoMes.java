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
        List<LancamentoDto> lancados = lancamentos.doMes(usuarioId, mes);
        Substituicao substituicao = Substituicao.pelos(lancados);
        List<ItemAutomatico> automaticos = Stream
                .concat(fixos.ocorrenciasDoMes(usuarioId, mes).stream(),
                        parcelamentos.parcelasDoMes(usuarioId, mes).stream())
                .filter(item -> !substituicao.troca(item.descricao()))
                .sorted(Comparator.comparing(ItemAutomatico::data)
                        .thenComparing(item -> Nomes.comparavel(item.descricao())))
                .toList();
        return new MesMontado(lancados, automaticos);
    }
}
