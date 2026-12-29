package br.com.financas.relatorio;

import br.com.financas.categoria.Natureza;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.List;

/** O que a tela de relatórios mostra. Nada daqui é gravado. */
record RelatorioAnual(int ano, List<Mes> meses, Total total, List<Categoria> categorias,
        List<PorNatureza> natureza) {

    /** REL-02 e REL-05. As proporções são só para desenhar as barras. */
    record Mes(String mes,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal receitas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal despesas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal saldo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal reservaDoMes,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentualPoupado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal saldoDaReserva,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barraReceitas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barraDespesas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal barraReserva) {
    }

    /** A soma dos 12 meses. {@code saldoDaReserva} é o do fim do ano. */
    record Total(
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal receitas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal despesas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal saldo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal reservaDoMes,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentualPoupado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal saldoDaReserva) {
    }

    /** REL-03. Diferença = meta − realizado. */
    record Categoria(Long categoriaId, String categoria, Natureza natureza,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal meta,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal realizado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal diferenca) {
    }

    /** REL-04. */
    record PorNatureza(Natureza natureza,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal meta,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal realizado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal diferenca) {
    }
}
