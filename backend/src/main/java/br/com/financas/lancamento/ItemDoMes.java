package br.com.financas.lancamento;

import java.time.LocalDate;

/** Um valor que entra no mês: lançamento, fixo ou parcela. Serve para os totais e as faturas. */
public interface ItemDoMes extends Movimento {

    Long categoriaId();

    String categoria();

    Long formaPagamentoId();

    String formaPagamento();

    /** Só no cartão. */
    LocalDate faturaVenceEm();
}
