package br.com.financas.painel;

import br.com.financas.formapagamento.FormaPagamento;
import br.com.financas.lancamento.ItemDoMes;
import br.com.financas.lancamento.ResumoDoMes;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Stream;

/** CAD-04: o total da fatura de um cartão no mês. Calculado na consulta, nunca gravado. */
record Fatura(Long formaPagamentoId, String cartao, LocalDate venceEm,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal total) {

    /**
     * Uma fatura por cartão, na ordem recebida. Só despesas somam: receita no cartão não é gasto.
     * O cartão desativado aparece apenas nos meses em que tem algum valor.
     */
    static List<Fatura> doMes(List<FormaPagamento> formas, List<ItemDoMes> doMes, YearMonth mes) {
        return formas.stream()
                .filter(forma -> forma.isCartao() && !forma.isExemplo()) // RN14
                .flatMap(cartao -> {
                    List<ItemDoMes> itens = doMes.stream()
                            .filter(l -> l.formaPagamentoId().equals(cartao.getId()))
                            .toList();
                    return cartao.isAtiva() || !itens.isEmpty()
                            ? Stream.of(new Fatura(cartao.getId(), cartao.getNome(),
                                    cartao.vencimentoNoMes(mes), ResumoDoMes.de(itens).despesas()))
                            : Stream.empty();
                })
                .toList();
    }
}
