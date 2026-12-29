package br.com.financas.mes;

import br.com.financas.lancamento.ItemAutomatico;
import br.com.financas.lancamento.ItemDoMes;

/**
 * Um fixo ou uma parcela que conta no mês, pelo valor que de fato conta: o do próprio item ou, se ele foi
 * trocado, o de cada lançamento que ficou no lugar (RN04 e RN05).
 */
public record Compromisso(ItemAutomatico.Origem origem, ItemDoMes item) {
}
