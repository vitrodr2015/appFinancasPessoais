package br.com.financas.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    record Aviso(String mensagem) {
    }

    private final ContaService contas;
    private final RecuperacaoSenhaService recuperacao;

    AuthController(ContaService contas, RecuperacaoSenhaService recuperacao) {
        this.contas = contas;
        this.recuperacao = recuperacao;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    ContaService.Sessao cadastrar(@Valid @RequestBody Pedidos.Cadastro pedido) {
        return contas.cadastrar(pedido);
    }

    @PostMapping("/entrar")
    ContaService.Sessao entrar(@Valid @RequestBody Pedidos.Entrada pedido) {
        return contas.entrar(pedido);
    }

    @PostMapping("/recuperar-senha")
    @ResponseStatus(HttpStatus.ACCEPTED)
    Aviso recuperar(@Valid @RequestBody Pedidos.Recuperacao pedido) {
        recuperacao.pedir(pedido.email());
        return new Aviso("Se houver uma conta com este e-mail, enviamos um link para criar uma nova senha.");
    }

    @PostMapping("/redefinir-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void redefinir(@Valid @RequestBody Pedidos.Redefinicao pedido) {
        recuperacao.redefinir(pedido.codigo(), pedido.novaSenha());
    }

    @GetMapping("/eu")
    ContaService.DadosDaConta eu(@AuthenticationPrincipal Long usuarioId) {
        return contas.consultar(usuarioId);
    }

    @DeleteMapping("/conta")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@AuthenticationPrincipal Long usuarioId, @Valid @RequestBody Pedidos.Exclusao pedido) {
        contas.excluir(usuarioId, pedido.senha());
    }
}
