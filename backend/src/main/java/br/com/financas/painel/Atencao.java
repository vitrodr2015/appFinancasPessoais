package br.com.financas.painel;

import br.com.financas.conferencia.Conferencia;
import br.com.financas.conferencia.EstadoDaCategoria;
import br.com.financas.parcelamento.ParcelaAtrasada;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * VIS-12: o que pede atenção, já filtrado e do mais importante para o menos: faturas do mês com valor, por
 * vencimento; categorias estouradas e depois em atenção, da maior proporção para a menor; parcelas atrasadas.
 */
record Atencao(List<Fatura> faturas, List<Conferencia.Categoria> categorias, List<ParcelaAtrasada> atrasadas) {

    /** Estouradas, atenção, dentro; em cada grupo, da maior proporção usada para a menor. */
    static final Comparator<Conferencia.Categoria> DA_MAIS_URGENTE = Comparator
            .comparingInt((Conferencia.Categoria c) -> urgencia(c.estado()))
            // sem percentual é meta zero com gasto, que vem na frente
            .thenComparing(Conferencia.Categoria::percentual,
                    Comparator.nullsFirst(Comparator.<BigDecimal>reverseOrder()));

    private static int urgencia(EstadoDaCategoria estado) {
        return switch (estado) {
            case ESTOUROU -> 0;
            case ATENCAO -> 1;
            case DENTRO -> 2;
            case SEM_META -> 3;
        };
    }

    static Atencao de(List<Fatura> faturas, Conferencia conferencia, List<ParcelaAtrasada> atrasadas) {
        return new Atencao(
                faturas.stream()
                        .filter(f -> f.total().signum() > 0)
                        .sorted(Comparator.comparing(Fatura::venceEm))
                        .toList(),
                conferencia.categorias().stream()
                        .filter(c -> c.estado() == EstadoDaCategoria.ESTOUROU
                                || c.estado() == EstadoDaCategoria.ATENCAO)
                        .sorted(DA_MAIS_URGENTE)
                        .toList(),
                atrasadas);
    }
}
