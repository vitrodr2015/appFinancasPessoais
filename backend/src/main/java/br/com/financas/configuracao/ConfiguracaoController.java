package br.com.financas.configuracao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/configuracoes")
class ConfiguracaoController {

    private static final String LIMITE_INVALIDO = "O limite de atenção deve ser um número inteiro de 1 a 100.";
    private static final String ANO_INVALIDO = "O ano inicial deve estar entre 2000 e 2100.";

    record Pedido(
            @NotNull(message = "Informe o limite de atenção.")
            @Min(value = 1, message = LIMITE_INVALIDO) @Max(value = 100, message = LIMITE_INVALIDO)
            Integer limiteAtencao,
            @NotNull(message = "Informe o ano inicial.")
            @Min(value = 2000, message = ANO_INVALIDO) @Max(value = 2100, message = ANO_INVALIDO)
            Integer anoInicial) {
    }

    record Resposta(int limiteAtencao, int anoInicial, List<ListaDeMeses.Mes> meses) {
        static Resposta de(Configuracao c) {
            return new Resposta(c.getLimiteAtencao(), c.getAnoInicial(), ListaDeMeses.aPartirDe(c.getAnoInicial()));
        }
    }

    private final ConfiguracaoService configuracoes;

    ConfiguracaoController(ConfiguracaoService configuracoes) {
        this.configuracoes = configuracoes;
    }

    @GetMapping
    Resposta consultar(@AuthenticationPrincipal Long usuarioId) {
        return Resposta.de(configuracoes.consultar(usuarioId));
    }

    @PutMapping
    Resposta alterar(@AuthenticationPrincipal Long usuarioId, @Valid @RequestBody Pedido pedido) {
        return Resposta.de(configuracoes.alterar(usuarioId, pedido.limiteAtencao(), pedido.anoInicial()));
    }
}
