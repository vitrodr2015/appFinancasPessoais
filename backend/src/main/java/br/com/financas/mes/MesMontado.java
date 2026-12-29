package br.com.financas.mes;

import br.com.financas.lancamento.ItemAutomatico;
import br.com.financas.lancamento.ItemDoMes;
import br.com.financas.lancamento.LancamentoDto;
import java.util.List;
import java.util.stream.Stream;

/**
 * O que conta no mês. {@code automaticos} são os fixos e parcelas que não foram trocados;
 * {@code compromissos}, todos os fixos e parcelas do mês, já com os valores que valem.
 */
public record MesMontado(List<LancamentoDto> lancamentos, List<ItemAutomatico> automaticos,
        List<Compromisso> compromissos) {

    public List<ItemDoMes> itens() {
        return Stream.<ItemDoMes>concat(lancamentos.stream(), automaticos.stream()).toList();
    }
}
