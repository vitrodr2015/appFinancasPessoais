package br.com.financas.reserva;

import br.com.financas.lancamento.TextoDoValor;
import br.com.financas.lancamento.ValorEmDinheiro;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.annotation.JsonDeserialize;

/** MET-01 a MET-04. */
@RestController
@RequestMapping("/api/v1/plano-reserva")
class PlanoReservaController {

    private static final String MESES = "Informe de 1 a 60 meses.";

    record Pedido(
            @NotNull(message = "Informe a renda (pode ser 0).") @ValorEmDinheiro(aceitaZero = true)
            @JsonDeserialize(using = TextoDoValor.class)
            String rendaInformada,
            @NotNull(message = "Escolha valor fixo ou percentual.") TipoAporte tipoAporte,
            @NotNull(message = "Escolha o modo.") ModoReserva modo,
            @NotNull(message = "Informe quanto guardar (pode ser 0).") @ValorEmDinheiro(aceitaZero = true)
            @JsonDeserialize(using = TextoDoValor.class)
            String aporte,
            @NotNull(message = "Informe quanto já está guardado (pode ser 0).") @ValorEmDinheiro(aceitaZero = true)
            @JsonDeserialize(using = TextoDoValor.class)
            String jaGuardado,
            @NotNull(message = MESES) @Min(value = 1, message = MESES) @Max(value = 60, message = MESES)
            Integer mesesDesejados) {
    }

    record Resposta(
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal rendaInformada,
            TipoAporte tipoAporte,
            ModoReserva modo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal aporte,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal jaGuardado,
            int mesesDesejados) {

        static Resposta de(PlanoReserva p) {
            return new Resposta(p.getRendaInformada(), p.getTipoAporte(), p.getModo(), p.getAporte(),
                    p.getJaGuardado(), p.getMesesDesejados());
        }
    }

    private final PlanoReservaService planos;

    PlanoReservaController(PlanoReservaService planos) {
        this.planos = planos;
    }

    @GetMapping
    Resposta consultar(@AuthenticationPrincipal Long usuarioId) {
        return Resposta.de(planos.consultar(usuarioId));
    }

    @PutMapping
    Resposta salvar(@AuthenticationPrincipal Long usuarioId, @Valid @RequestBody Pedido pedido) {
        return Resposta.de(planos.salvar(usuarioId, pedido));
    }
}
