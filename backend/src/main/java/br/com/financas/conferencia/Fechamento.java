package br.com.financas.conferencia;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** CON-01: renda − valor a guardar − metas, com a explicação da diferença. */
record Fechamento(Situacao situacao,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal renda,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal aporte,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal metas,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal diferenca,
        String mensagem) {

    enum Situacao {
        FECHA, SOBRA, PASSA
    }

    /** {@code editadas}: quantas metas foram alteradas à mão. {@code temPeso}: alguma categoria recebe sugestão. */
    static Fechamento de(BigDecimal renda, BigDecimal aporte, BigDecimal metas, long editadas, boolean temPeso) {
        BigDecimal diferenca = renda.subtract(aporte).subtract(metas);
        Situacao situacao = diferenca.signum() == 0 ? Situacao.FECHA
                : diferenca.signum() > 0 ? Situacao.SOBRA : Situacao.PASSA;
        String conta = "Renda de " + reais(renda) + ", " + reais(aporte) + " a guardar e " + reais(metas)
                + " em metas.";
        StringBuilder mensagem = new StringBuilder(switch (situacao) {
            case FECHA -> "Fecha: toda a renda tem destino. " + conta;
            case SOBRA -> "Sobram " + reais(diferenca) + " sem destino. " + conta;
            case PASSA -> "Passa em " + reais(diferenca.negate()) + " da renda. " + conta;
        });
        if (situacao != Situacao.FECHA && editadas > 0) {
            mensagem.append(editadas == 1 ? " Há 1 meta editada à mão." : " Há " + editadas + " metas editadas à mão.");
        }
        if (aporte.compareTo(renda) > 0) {
            mensagem.append(" O valor a guardar é maior que a renda: reduza-o ou confira a renda no plano.");
        } else if (situacao == Situacao.SOBRA) {
            mensagem.append(temPeso
                    ? " Aumente alguma meta ou o valor a guardar."
                    : " Nenhuma categoria de despesa ativa tem peso acima de zero para receber meta.");
        } else if (situacao == Situacao.PASSA) {
            mensagem.append(" Reduza alguma meta, volte às sugeridas ou guarde menos.");
        }
        return new Fechamento(situacao, renda, aporte, metas, diferenca, mensagem.toString());
    }

    private static String reais(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(valor);
    }
}
