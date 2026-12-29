package br.com.financas.conferencia;

import br.com.financas.lancamento.MesDaConsulta;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conferencia")
class ConferenciaController {

    private final ConferenciaService conferencia;
    private final MesDaConsulta meses;

    ConferenciaController(ConferenciaService conferencia, MesDaConsulta meses) {
        this.conferencia = conferencia;
        this.meses = meses;
    }

    @GetMapping
    Conferencia consultar(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String mes) {
        return conferencia.doMes(usuarioId, meses.ler(mes));
    }
}
