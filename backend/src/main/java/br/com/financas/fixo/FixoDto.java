package br.com.financas.fixo;

import br.com.financas.categoria.TipoCategoria;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

/** O fixo como a API o devolve. {@code noMes} só vem na lista (FIX-03). */
record FixoDto(Long id, String nome, Long categoriaId, String categoria, Long formaPagamentoId,
        String formaPagamento, TipoCategoria tipo, @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valor,
        int dia, YearMonth inicio, YearMonth fim, NoMes noMes, boolean exemplo) {

    /**
     * A ocorrência gerada no mês consultado. {@code data} e {@code contaEm} são nulos fora do período;
     * {@code faturaVenceEm}, também fora do cartão.
     */
    record NoMes(SituacaoNoMes situacao, LocalDate data, LocalDate faturaVenceEm, YearMonth contaEm) {
    }

    static FixoDto de(Fixo f, NoMes noMes) {
        return new FixoDto(f.getId(), f.getNome(), f.getCategoria().getId(), f.getCategoria().getNome(),
                f.getFormaPagamento().getId(), f.getFormaPagamento().getNome(), f.getCategoria().getTipo(),
                f.getValor(), f.getDia(), f.getInicio(), f.getFim(), noMes, f.isExemplo());
    }
}
