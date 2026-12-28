package br.com.financas.parcelamento;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.IntStream;

/**
 * VIS-09: a dívida parcelada. {@code contratos} conta todos, inclusive os quitados; {@code quitacao} é o
 * vencimento da última parcela ainda não paga e é nula sem dívida. {@code meses} são as parcelas não pagas
 * dos 12 meses a partir do atual; as atrasadas de meses passados estão no saldo, mas não neles.
 */
public record Divida(int contratos, int parcelasRestantes, int atrasadas,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal saldo, LocalDate quitacao, List<Mes> meses) {

    static final int MESES = 12;

    public record Mes(YearMonth mes, int quantidade, @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal total) {
    }

    static Divida de(List<Cronograma> contratos, LocalDate hoje) {
        BigDecimal zero = BigDecimal.ZERO.setScale(2);
        List<Mes> meses = IntStream.range(0, MESES)
                .mapToObj(i -> YearMonth.from(hoje).plusMonths(i))
                .map(mes -> {
                    List<BigDecimal> valores = contratos.stream()
                            .filter(c -> c.parcelaNoMes(mes).stream().anyMatch(n -> !c.paga(n)))
                            .map(Cronograma::valor)
                            .toList();
                    return new Mes(mes, valores.size(), valores.stream().reduce(zero, BigDecimal::add));
                })
                .toList();
        return new Divida(contratos.size(),
                contratos.stream().mapToInt(Cronograma::restantes).sum(),
                contratos.stream().mapToInt(c -> c.atrasadas(hoje)).sum(),
                contratos.stream().map(Cronograma::saldo).reduce(zero, BigDecimal::add),
                contratos.stream().filter(c -> c.restantes() > 0).map(Cronograma::quitacao)
                        .max(LocalDate::compareTo).orElse(null),
                meses);
    }
}
