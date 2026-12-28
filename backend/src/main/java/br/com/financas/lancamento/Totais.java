package br.com.financas.lancamento;

import br.com.financas.categoria.TipoCategoria;
import br.com.financas.comum.Nomes;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** LAN-05: totais por categoria e por forma de pagamento, em ordem de nome. */
final class Totais {

    /** A categoria tem um tipo só, então basta um total. */
    record PorCategoria(Long id, String nome, TipoCategoria tipo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal total) {
    }

    /** A mesma forma paga e recebe: somar tipos diferentes não faria sentido. */
    record PorForma(Long id, String nome, boolean cartao,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal receitas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal despesas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal guardado,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal retirado) {
    }

    private Totais() {
    }

    static List<PorCategoria> porCategoria(List<LancamentoDto> lancamentos) {
        return agrupar(lancamentos, LancamentoDto::categoriaId).stream()
                .map(grupo -> {
                    LancamentoDto primeiro = grupo.getFirst();
                    BigDecimal total = grupo.stream().map(LancamentoDto::valor)
                            .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
                    return new PorCategoria(primeiro.categoriaId(), primeiro.categoria(), primeiro.tipo(), total);
                })
                .sorted(Comparator.comparing((PorCategoria t) -> Nomes.comparavel(t.nome())))
                .toList();
    }

    static List<PorForma> porForma(List<LancamentoDto> lancamentos) {
        return agrupar(lancamentos, LancamentoDto::formaPagamentoId).stream()
                .map(grupo -> {
                    LancamentoDto primeiro = grupo.getFirst();
                    ResumoDoMes r = ResumoDoMes.de(grupo);
                    return new PorForma(primeiro.formaPagamentoId(), primeiro.formaPagamento(),
                            primeiro.faturaVenceEm() != null, r.receitas(), r.despesas(), r.guardado(),
                            r.retirado());
                })
                .sorted(Comparator.comparing((PorForma t) -> Nomes.comparavel(t.nome())))
                .toList();
    }

    private static Collection<List<LancamentoDto>> agrupar(List<LancamentoDto> lancamentos,
            Function<LancamentoDto, Long> chave) {
        return lancamentos.stream().collect(Collectors.groupingBy(chave)).values();
    }
}
