package br.com.financas.conferencia;

import br.com.financas.categoria.Natureza;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.List;

/** O que a tela de conferência mostra. Nada daqui é gravado. */
public record Conferencia(String mes, Fechamento fechamento, List<Categoria> categorias, Reserva reserva,
        List<PorNatureza> natureza) {

    /**
     * CON-02 e CON-03. {@code media} e {@code percentual} podem não existir. {@code barra} é o comprimento, de 0 a
     * 100, da barra de realizado contra a meta (VIS-17).
     */
    public record Categoria(Long categoriaId, String categoria, Natureza natureza, boolean ativa,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal meta,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal media,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal realizado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentual,
            EstadoDaCategoria estado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal parcelas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal livre,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barra) {
    }

    /** CON-04. */
    public record Reserva(
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal media,
            int mesesDesejados,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal meta,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal guardado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal falta,
            Long mesesParaCompletar,
            String previsao,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal cobertura) {
    }

    /** CON-05. */
    public record PorNatureza(Natureza natureza,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal meta,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal realizado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal diferenca) {
    }
}
