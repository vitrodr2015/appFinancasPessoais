package br.com.financas.lancamento;

import br.com.financas.comum.ErroDaApi;
import java.time.Clock;
import java.time.Year;
import java.time.YearMonth;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** VIS-01: o parâmetro {@code mes} (AAAA-MM). Sem ele, vale o mês atual do relógio do servidor. */
@Component
public class MesDaConsulta {

    private static final Pattern FORMATO = Pattern.compile("(20\\d\\d|210[0-2])-(0[1-9]|1[0-2])");
    private static final Pattern ANO = Pattern.compile("20\\d\\d|210[0-2]");

    private final Clock relogio;

    MesDaConsulta(Clock relogio) {
        this.relogio = relogio;
    }

    public YearMonth ler(String mes) {
        if (mes == null) {
            return YearMonth.now(relogio);
        }
        if (!FORMATO.matcher(mes).matches()) {
            throw ErroDaApi.campoInvalido("mes", "Informe o mês como AAAA-MM, por exemplo 2027-03.");
        }
        return YearMonth.parse(mes);
    }

    /** O parâmetro {@code ano} (AAAA). Sem ele, vale o ano atual. */
    public int lerAno(String ano) {
        if (ano == null) {
            return Year.now(relogio).getValue();
        }
        if (!ANO.matcher(ano).matches()) {
            throw ErroDaApi.campoInvalido("ano", "Informe um ano de 2000 a 2102.");
        }
        return Integer.parseInt(ano);
    }
}
