package br.com.financas.configuracao;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** CAD-06: 36 meses a partir de janeiro do ano inicial. */
final class ListaDeMeses {

    static final int QUANTIDADE = 36;
    private static final DateTimeFormatter ROTULO =
            DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.of("pt", "BR"));

    record Mes(String valor, String rotulo) {
    }

    private ListaDeMeses() {
    }

    static List<Mes> aPartirDe(int anoInicial) {
        YearMonth primeiro = YearMonth.of(anoInicial, 1);
        return IntStream.range(0, QUANTIDADE)
                .mapToObj(primeiro::plusMonths)
                .map(mes -> new Mes(mes.toString(), ROTULO.format(mes)))
                .toList();
    }
}
