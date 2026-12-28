package br.com.financas.configuracao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** VIS-01: os meses que o usuário pode escolher, e qual é o de hoje pelo relógio do servidor. */
@RestController
@RequestMapping("/api/v1/meses")
class MesesController {

    record Resposta(LocalDate hoje, String atual, List<ListaDeMeses.Mes> meses) {
    }

    private final ConfiguracaoService configuracoes;
    private final Clock relogio;

    MesesController(ConfiguracaoService configuracoes, Clock relogio) {
        this.configuracoes = configuracoes;
        this.relogio = relogio;
    }

    @GetMapping
    Resposta consultar(@AuthenticationPrincipal Long usuarioId) {
        LocalDate hoje = LocalDate.now(relogio);
        YearMonth atual = YearMonth.from(hoje);
        return new Resposta(hoje, atual.toString(),
                ListaDeMeses.incluindo(configuracoes.consultar(usuarioId).getAnoInicial(), atual));
    }
}
