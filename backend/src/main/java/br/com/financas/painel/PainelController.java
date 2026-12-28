package br.com.financas.painel;

import br.com.financas.formapagamento.FormaPagamentoService;
import br.com.financas.lancamento.LancamentoDto;
import br.com.financas.lancamento.ItemAutomatico;
import br.com.financas.lancamento.ItemDoMes;
import br.com.financas.lancamento.MesDaConsulta;
import br.com.financas.lancamento.ResumoDoMes;
import br.com.financas.mes.MesMontado;
import br.com.financas.mes.MontadorDoMes;
import br.com.financas.parcelamento.Divida;
import br.com.financas.parcelamento.ParcelamentoService;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.time.YearMonth;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * VIS-02, VIS-08, VIS-09, CAD-04 e LAN-06: o resumo, os lançamentos recentes, o que entra sozinho e as faturas
 * do mês, mais a dívida parcelada (que é a partir de hoje, qualquer que seja o mês consultado).
 */
@RestController
@RequestMapping("/api/v1/painel")
class PainelController {

    static final int RECENTES = 5;

    record Painel(String mes, @JsonUnwrapped ResumoDoMes resumo, int quantidade, List<LancamentoDto> recentes,
            List<ItemAutomatico> automaticos, List<Fatura> faturas, Divida divida) {
    }

    private final MontadorDoMes montador;
    private final ParcelamentoService parcelamentos;
    private final FormaPagamentoService formas;
    private final MesDaConsulta meses;

    PainelController(MontadorDoMes montador, ParcelamentoService parcelamentos, FormaPagamentoService formas,
            MesDaConsulta meses) {
        this.montador = montador;
        this.parcelamentos = parcelamentos;
        this.formas = formas;
        this.meses = meses;
    }

    @GetMapping
    Painel consultar(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String mes) {
        YearMonth escolhido = meses.ler(mes);
        MesMontado montado = montador.montar(usuarioId, escolhido);
        List<ItemDoMes> itens = montado.itens();
        return new Painel(escolhido.toString(), ResumoDoMes.de(itens), montado.lancamentos().size(),
                montado.lancamentos().stream().limit(RECENTES).toList(), montado.automaticos(),
                Fatura.doMes(formas.listar(usuarioId), itens, escolhido), parcelamentos.divida(usuarioId));
    }
}
