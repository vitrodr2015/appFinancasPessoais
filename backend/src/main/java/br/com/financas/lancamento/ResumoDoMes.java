package br.com.financas.lancamento;

import br.com.financas.categoria.TipoCategoria;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.List;

/** Totais de um conjunto de movimentos. Calculados na consulta, nunca gravados. */
public record ResumoDoMes(
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal receitas,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal despesas,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal guardado,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal retirado,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal reservaDoMes,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal saldo) {

    public static ResumoDoMes de(List<? extends Movimento> movimentos) {
        BigDecimal receitas = somar(movimentos, TipoCategoria.RECEITA);
        BigDecimal despesas = somar(movimentos, TipoCategoria.DESPESA);
        BigDecimal guardado = somar(movimentos, TipoCategoria.GUARDAR);
        BigDecimal retirado = somar(movimentos, TipoCategoria.RETIRAR);
        // RN07: guardar e retirar mexem só na reserva
        BigDecimal reserva = guardado.subtract(retirado);
        // RN08: receitas − despesas − (guardado − retirado)
        BigDecimal saldo = receitas.subtract(despesas).subtract(reserva);
        return new ResumoDoMes(receitas, despesas, guardado, retirado, reserva, saldo);
    }

    private static BigDecimal somar(List<? extends Movimento> movimentos, TipoCategoria tipo) {
        return movimentos.stream()
                .filter(m -> m.tipo() == tipo)
                .map(Movimento::valor)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
