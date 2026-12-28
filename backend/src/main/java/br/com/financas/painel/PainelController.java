package br.com.financas.painel;

import br.com.financas.lancamento.LancamentoDto;
import br.com.financas.lancamento.LancamentoService;
import br.com.financas.lancamento.MesDaConsulta;
import br.com.financas.lancamento.ResumoDoMes;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.time.YearMonth;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** VIS-02 e VIS-08: o resumo e os lançamentos recentes do mês. */
@RestController
@RequestMapping("/api/v1/painel")
class PainelController {

    static final int RECENTES = 5;

    record Painel(String mes, @JsonUnwrapped ResumoDoMes resumo, int quantidade, List<LancamentoDto> recentes) {
    }

    private final LancamentoService lancamentos;
    private final MesDaConsulta meses;

    PainelController(LancamentoService lancamentos, MesDaConsulta meses) {
        this.lancamentos = lancamentos;
        this.meses = meses;
    }

    @GetMapping
    Painel consultar(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String mes) {
        YearMonth escolhido = meses.ler(mes);
        List<LancamentoDto> doMes = lancamentos.doMes(usuarioId, escolhido);
        return new Painel(escolhido.toString(), ResumoDoMes.de(doMes), doMes.size(),
                doMes.stream().limit(RECENTES).toList());
    }
}
