package br.com.financas.mes;

import br.com.financas.lancamento.ItemAutomatico;
import br.com.financas.lancamento.LancamentoDto;
import br.com.financas.lancamento.MesDaConsulta;
import br.com.financas.lancamento.Totais;
import java.time.YearMonth;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** LAN-05 e LAN-06: os lançamentos do mês, o que entra sozinho e os totais de tudo. */
@RestController
@RequestMapping("/api/v1/lancamentos")
class LancamentosDoMesController {

    record DoMes(String mes, List<LancamentoDto> lancamentos, List<ItemAutomatico> automaticos,
            List<Totais.PorCategoria> porCategoria, List<Totais.PorForma> porFormaPagamento) {
    }

    private final MontadorDoMes montador;
    private final MesDaConsulta meses;

    LancamentosDoMesController(MontadorDoMes montador, MesDaConsulta meses) {
        this.montador = montador;
        this.meses = meses;
    }

    @GetMapping
    DoMes listar(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String mes) {
        YearMonth escolhido = meses.ler(mes);
        MesMontado montado = montador.montar(usuarioId, escolhido);
        return new DoMes(escolhido.toString(), montado.lancamentosParaListar(), montado.automaticosParaListar(),
                Totais.porCategoria(montado.itens()), Totais.porForma(montado.itens()));
    }
}
