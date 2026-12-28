package br.com.financas.lancamento;

import br.com.financas.comum.Nomes;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.annotation.JsonDeserialize;

@RestController
@RequestMapping("/api/v1/lancamentos")
class LancamentoController {

    record Pedido(
            @NotBlank(message = "Informe a data.") @DataDeLancamento String data,
            @NotBlank(message = "Informe a descrição.")
            @Size(max = 100, message = "A descrição pode ter no máximo 100 caracteres.")
            String descricao,
            @NotNull(message = "Escolha a categoria.") Long categoriaId,
            @NotNull(message = "Escolha a forma de pagamento.") Long formaPagamentoId,
            @NotNull(message = "Informe o valor.") @ValorEmDinheiro
            @JsonDeserialize(using = TextoDoValor.class)
            String valor,
            @Size(max = 500, message = "A observação pode ter no máximo 500 caracteres.")
            String observacao) {

        /** Caracteres de controle (fora quebra de linha e tabulação) e metades soltas de emoji. */
        private static final Pattern INDESEJADOS = Pattern.compile("[\\p{Cc}\\p{Cs}&&[^\\n\\t]]");

        Pedido {
            descricao = Nomes.limpar(descricao);
            observacao = limparObservacao(observacao);
        }

        private static String limparObservacao(String texto) {
            if (texto == null) {
                return null;
            }
            String limpo = INDESEJADOS.matcher(texto.replace("\r\n", "\n")).replaceAll("").strip();
            return limpo.isEmpty() ? null : limpo;
        }
    }

    record DoMes(String mes, List<LancamentoDto> lancamentos, List<Totais.PorCategoria> porCategoria,
            List<Totais.PorForma> porFormaPagamento) {
    }

    private final LancamentoService lancamentos;
    private final MesDaConsulta meses;

    LancamentoController(LancamentoService lancamentos, MesDaConsulta meses) {
        this.lancamentos = lancamentos;
        this.meses = meses;
    }

    @GetMapping
    DoMes listar(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String mes) {
        var escolhido = meses.ler(mes);
        List<LancamentoDto> lista = lancamentos.doMes(usuarioId, escolhido);
        return new DoMes(escolhido.toString(), lista, Totais.porCategoria(lista), Totais.porForma(lista));
    }

    @GetMapping("/{id}")
    LancamentoDto consultar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        return lancamentos.consultar(usuarioId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    LancamentoDto criar(@AuthenticationPrincipal Long usuarioId, @Valid @RequestBody Pedido pedido) {
        return lancamentos.criar(usuarioId, pedido);
    }

    @PutMapping("/{id}")
    LancamentoDto editar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id,
            @Valid @RequestBody Pedido pedido) {
        return lancamentos.editar(usuarioId, id, pedido);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        lancamentos.excluir(usuarioId, id);
    }
}
