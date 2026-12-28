package br.com.financas.parcelamento;

import br.com.financas.comum.Nomes;
import br.com.financas.lancamento.DataDeLancamento;
import br.com.financas.lancamento.TextoDoValor;
import br.com.financas.lancamento.ValorEmDinheiro;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.annotation.JsonDeserialize;

@RestController
@RequestMapping("/api/v1/parcelamentos")
class ParcelamentoController {

    private static final String QUANTIDADE = "Informe de 1 a 60 parcelas.";
    private static final String PAGAS = "Informe quantas já foram pagas, de 0 ao número de parcelas.";

    record Pedido(
            @NotBlank(message = "Informe o nome.")
            @Size(max = 90, message = "O nome pode ter no máximo 90 caracteres.")
            String nome,
            @NotNull(message = "Escolha a categoria.") Long categoriaId,
            @NotNull(message = "Escolha a forma de pagamento.") Long formaPagamentoId,
            @NotNull(message = "Informe o valor da parcela.") @ValorEmDinheiro
            @JsonDeserialize(using = TextoDoValor.class)
            String valorParcela,
            @NotNull(message = QUANTIDADE) @Min(value = 1, message = QUANTIDADE)
            @Max(value = 60, message = QUANTIDADE)
            Integer quantidade,
            @NotBlank(message = "Informe a data.") @DataDeLancamento String data,
            @NotNull(message = PAGAS) @Min(value = 0, message = PAGAS) Integer jaPagas) {

        Pedido {
            nome = Nomes.limpar(nome);
        }
    }

    private final ParcelamentoService parcelamentos;

    ParcelamentoController(ParcelamentoService parcelamentos) {
        this.parcelamentos = parcelamentos;
    }

    @GetMapping
    List<ParcelamentoDto> listar(@AuthenticationPrincipal Long usuarioId) {
        return parcelamentos.listar(usuarioId);
    }

    @GetMapping("/{id}")
    ParcelamentoDto consultar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        return parcelamentos.consultar(usuarioId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ParcelamentoDto criar(@AuthenticationPrincipal Long usuarioId, @Valid @RequestBody Pedido pedido) {
        return parcelamentos.criar(usuarioId, pedido);
    }

    @PutMapping("/{id}")
    ParcelamentoDto editar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id,
            @Valid @RequestBody Pedido pedido) {
        return parcelamentos.editar(usuarioId, id, pedido);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        parcelamentos.excluir(usuarioId, id);
    }
}
