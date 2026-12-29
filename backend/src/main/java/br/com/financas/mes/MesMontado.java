package br.com.financas.mes;

import br.com.financas.lancamento.ItemAutomatico;
import br.com.financas.lancamento.ItemDoMes;
import br.com.financas.lancamento.LancamentoDto;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * O que conta no mês. {@code automaticos} são os fixos e parcelas que não foram trocados;
 * {@code compromissos}, todos os fixos e parcelas do mês, já com os valores que valem. Os de exemplo ficam à
 * parte, só para as listas: não entram em nenhuma conta (RN14).
 */
public record MesMontado(List<LancamentoDto> lancamentos, List<ItemAutomatico> automaticos,
        List<Compromisso> compromissos, List<LancamentoDto> lancamentosDeExemplo,
        List<ItemAutomatico> automaticosDeExemplo) {

    /** O que entra nas contas. */
    public List<ItemDoMes> itens() {
        return Stream.<ItemDoMes>concat(lancamentos.stream(), automaticos.stream()).toList();
    }

    /** Para mostrar: os do usuário primeiro, para um exemplo nunca tirar o lugar deles. */
    public List<LancamentoDto> lancamentosParaListar() {
        return Stream.concat(lancamentos.stream(), lancamentosDeExemplo.stream()).toList();
    }

    public List<ItemAutomatico> automaticosParaListar() {
        return Stream.concat(automaticos.stream(), automaticosDeExemplo.stream())
                .sorted(Comparator.comparing(ItemAutomatico::data))
                .toList();
    }
}
