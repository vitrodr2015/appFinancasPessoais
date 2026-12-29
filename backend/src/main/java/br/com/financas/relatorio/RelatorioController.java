package br.com.financas.relatorio;

import br.com.financas.lancamento.MesDaConsulta;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REL-01: o ano vem em {@code ano}; sem ele, o atual. */
@RestController
@RequestMapping("/api/v1/relatorios")
class RelatorioController {

    private final RelatorioService relatorios;
    private final MesDaConsulta meses;

    RelatorioController(RelatorioService relatorios, MesDaConsulta meses) {
        this.relatorios = relatorios;
        this.meses = meses;
    }

    @GetMapping
    RelatorioAnual consultar(@AuthenticationPrincipal Long usuarioId,
            @RequestParam(required = false) String ano) {
        return relatorios.doAno(usuarioId, meses.lerAno(ano));
    }
}
