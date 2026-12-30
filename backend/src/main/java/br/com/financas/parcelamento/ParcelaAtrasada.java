package br.com.financas.parcelamento;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Parcela vencida e não paga (RN06). */
public record ParcelaAtrasada(Long parcelamentoId, String descricao, LocalDate vencimento,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valor) {
}
