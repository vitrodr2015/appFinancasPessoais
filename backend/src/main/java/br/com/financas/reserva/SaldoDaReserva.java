package br.com.financas.reserva;

import br.com.financas.lancamento.LancamentoDto;
import br.com.financas.lancamento.ResumoDoMes;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/** RN07: o já guardado, mais o que foi guardado, menos o que foi retirado, até o fim do mês. */
public final class SaldoDaReserva {

    private SaldoDaReserva() {
    }

    public static BigDecimal em(BigDecimal jaGuardado, List<LancamentoDto> movimentos, YearMonth mes) {
        return jaGuardado.add(ResumoDoMes.de(movimentos.stream()
                .filter(m -> !m.contaEm().isAfter(mes))
                .toList()).reservaDoMes());
    }
}
