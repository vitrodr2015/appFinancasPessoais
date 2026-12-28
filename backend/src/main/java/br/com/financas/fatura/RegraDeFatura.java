package br.com.financas.fatura;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * RN02, a regra da fatura do cartão, sem nada de banco ou de tela. O gasto conta no mês do vencimento
 * devolvido. Lançamentos usam hoje; fixos e parcelas usarão a mesma conta.
 */
public final class RegraDeFatura {

    /** Quantos meses, no máximo, o vencimento fica à frente do mês da compra. */
    public static final int MESES_DE_DEFASAGEM = 2;

    private RegraDeFatura() {
    }

    /** Os dias são os cadastrados no cartão, de 1 a 31. */
    public static LocalDate vencimento(LocalDate compra, int diaFechamento, int diaVencimento) {
        YearMonth mes = YearMonth.from(compra);
        // no dia do fechamento ou depois, a compra vai para o ciclo seguinte
        if (compra.getDayOfMonth() >= Math.min(diaFechamento, mes.lengthOfMonth())) {
            mes = mes.plusMonths(1);
        }
        // compara os dias cadastrados, não os ajustados ao tamanho do mês
        if (diaVencimento <= diaFechamento) {
            mes = mes.plusMonths(1);
        }
        return noDia(mes, diaVencimento);
    }

    /** O dia do mês, ou o último dia quando ele não existe. */
    public static LocalDate noDia(YearMonth mes, int dia) {
        return mes.atDay(Math.min(dia, mes.lengthOfMonth()));
    }
}
