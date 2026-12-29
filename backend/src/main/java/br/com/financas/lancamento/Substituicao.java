package br.com.financas.lancamento;

import br.com.financas.comum.Nomes;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RN04 e RN05: o lançamento com o nome de um fixo ou de uma parcela fica no lugar dele. Receba só as
 * descrições dos lançamentos que contam no mês em que o fixo ou a parcela conta.
 */
public final class Substituicao {

    private final Set<String> nomes;

    public Substituicao(Collection<String> descricoesDoMes) {
        this.nomes = descricoesDoMes.stream().map(Nomes::comparavel).collect(Collectors.toSet());
    }

    public static Substituicao pelos(Collection<LancamentoDto> lancamentosDoMes) {
        return new Substituicao(lancamentosDoMes.stream()
                .filter(l -> !l.exemplo()) // RN14
                .map(LancamentoDto::descricao)
                .toList());
    }

    public boolean troca(String nome) {
        return nomes.contains(Nomes.comparavel(nome));
    }
}
