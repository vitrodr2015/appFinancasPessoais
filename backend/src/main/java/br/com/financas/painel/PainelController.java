package br.com.financas.painel;

import br.com.financas.formapagamento.FormaPagamentoService;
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

/** VIS-02, VIS-08 e CAD-04: o resumo, os lançamentos recentes e as faturas do mês. */
@RestController
@RequestMapping("/api/v1/painel")
class PainelController {

    static final int RECENTES = 5;

    record Painel(String mes, @JsonUnwrapped ResumoDoMes resumo, int quantidade, List<LancamentoDto> recentes,
            List<Fatura> faturas) {
    }

    private final LancamentoService lancamentos;
    private final FormaPagamentoService formas;
    private final MesDaConsulta meses;

    PainelController(LancamentoService lancamentos, FormaPagamentoService formas, MesDaConsulta meses) {
        this.formas = formas;
        this.lancamentos = lancamentos;
        this.meses = meses;
    }

    @GetMapping
    Painel consultar(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String mes) {
        YearMonth escolhido = meses.ler(mes);
        List<LancamentoDto> doMes = lancamentos.doMes(usuarioId, escolhido);
        return new Painel(escolhido.toString(), ResumoDoMes.de(doMes), doMes.size(),
                doMes.stream().limit(RECENTES).toList(),
                Fatura.doMes(formas.listar(usuarioId), doMes, escolhido));
    }
}
