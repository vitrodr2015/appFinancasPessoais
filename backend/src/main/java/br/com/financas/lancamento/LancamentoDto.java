package br.com.financas.lancamento;

import br.com.financas.categoria.TipoCategoria;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;

/** O lançamento como a API o devolve. O dinheiro vai como texto, para nenhum cliente perder centavos. */
public record LancamentoDto(Long id, LocalDate data, String descricao, Long categoriaId, String categoria,
        Long formaPagamentoId, String formaPagamento, TipoCategoria tipo,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valor, String observacao) implements Movimento {

    static LancamentoDto de(Lancamento l) {
        return new LancamentoDto(l.getId(), l.getData(), l.getDescricao(), l.getCategoria().getId(),
                l.getCategoria().getNome(), l.getFormaPagamento().getId(), l.getFormaPagamento().getNome(),
                l.getTipo(), l.getValor(), l.getObservacao());
    }
}
