package br.com.financas.parcelamento;

import br.com.financas.categoria.TipoCategoria;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

/** O contrato como a API o devolve, com o que se calcula dele na hora (PAR-02). */
record ParcelamentoDto(Long id, String nome, Long categoriaId, String categoria, Long formaPagamentoId,
        String formaPagamento, TipoCategoria tipo,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valorParcela, int quantidade, LocalDate data,
        int jaPagas, int vencidas, int atrasadas, int restantes,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal saldo, LocalDate quitacao, Parcela proxima,
        List<Parcela> parcelas, boolean exemplo) {

    record Parcela(int numero, String descricao, LocalDate vencimento, boolean paga, boolean atrasada) {
    }

    static ParcelamentoDto de(Parcelamento p, LocalDate hoje) {
        Cronograma c = p.cronograma();
        List<Parcela> parcelas = IntStream.rangeClosed(1, c.quantidade())
                .mapToObj(n -> new Parcela(n, Cronograma.descricao(p.getNome(), n, c.quantidade()), c.vencimento(n),
                        c.paga(n), c.atrasada(n, hoje)))
                .toList();
        Parcela proxima = c.proxima().isPresent() ? parcelas.get(c.proxima().getAsInt() - 1) : null;
        return new ParcelamentoDto(p.getId(), p.getNome(), p.getCategoria().getId(), p.getCategoria().getNome(),
                p.getFormaPagamento().getId(), p.getFormaPagamento().getNome(), p.getCategoria().getTipo(),
                p.getValorParcela(), p.getQuantidade(), p.getData(), p.getJaPagas(), c.vencidas(hoje),
                c.atrasadas(hoje), c.restantes(), c.saldo(), c.quitacao(), proxima, parcelas, p.isExemplo());
    }
}
