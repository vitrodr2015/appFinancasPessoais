package br.com.financas.lancamento;

import br.com.financas.categoria.TipoCategoria;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * LAN-06: um fixo ou uma parcela incluídos no mês sem lançamento. Calculado na consulta, nunca gravado.
 * {@code origemId} é o do fixo ou do parcelamento. {@code atrasada} só vale para parcela (RN06).
 */
public record ItemAutomatico(Origem origem, Long origemId, String descricao, LocalDate data, Long categoriaId,
        String categoria, Long formaPagamentoId, String formaPagamento, TipoCategoria tipo,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valor, LocalDate faturaVenceEm, YearMonth contaEm,
        boolean atrasada, boolean exemplo) implements ItemDoMes {

    public enum Origem {
        FIXO, PARCELA
    }
}
