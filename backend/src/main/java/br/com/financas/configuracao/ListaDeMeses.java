package br.com.financas.configuracao;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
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

    /** A lista do usuário, com o mês atual acrescentado se estiver fora dela (VIS-01). */
    static List<Mes> incluindo(int anoInicial, YearMonth atual) {
        List<Mes> meses = new ArrayList<>(aPartirDe(anoInicial));
        if (meses.stream().noneMatch(m -> m.valor().equals(atual.toString()))) {
            meses.add(de(atual));
            // AAAA-MM em ordem de texto é ordem de tempo
            meses.sort(Comparator.comparing(Mes::valor));
        }
        return meses;
    }

    static List<Mes> aPartirDe(int anoInicial) {
        YearMonth primeiro = YearMonth.of(anoInicial, 1);
        return IntStream.range(0, QUANTIDADE)
                .mapToObj(primeiro::plusMonths)
                .map(ListaDeMeses::de)
                .toList();
    }

    private static Mes de(YearMonth mes) {
        return new Mes(mes.toString(), ROTULO.format(mes));
    }
}
