package br.com.financas.formapagamento;

import br.com.financas.comum.Nomes;
import br.com.financas.comum.Situacao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/formas-pagamento")
class FormaPagamentoController {

    record Pedido(
            @NotBlank(message = "Informe o nome.")
            @Size(max = 60, message = "O nome pode ter no máximo 60 caracteres.")
            String nome,
            Boolean cartao,
            Integer diaFechamento,
            Integer diaVencimento) {

        Pedido {
            nome = Nomes.limpar(nome);
        }
    }

    private final FormaPagamentoService formas;

    FormaPagamentoController(FormaPagamentoService formas) {
        this.formas = formas;
    }

    @GetMapping
    List<FormaPagamento> listar(@AuthenticationPrincipal Long usuarioId) {
        return formas.listar(usuarioId);
    }

    @GetMapping("/{id}")
    FormaPagamento consultar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        return formas.consultar(usuarioId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    FormaPagamento criar(@AuthenticationPrincipal Long usuarioId, @Valid @RequestBody Pedido pedido) {
        return formas.criar(usuarioId, pedido);
    }

    @PutMapping("/{id}")
    FormaPagamento editar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id,
            @Valid @RequestBody Pedido pedido) {
        return formas.editar(usuarioId, id, pedido);
    }

    @PatchMapping("/{id}/situacao")
    FormaPagamento situacao(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id,
            @Valid @RequestBody Situacao pedido) {
        return formas.definirAtiva(usuarioId, id, pedido.ativa());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        formas.excluir(usuarioId, id);
    }
}
