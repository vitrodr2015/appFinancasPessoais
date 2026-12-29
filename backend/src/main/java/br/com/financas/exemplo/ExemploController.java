package br.com.financas.exemplo;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** VIS-10: os dados de demonstração são opcionais e saem todos de uma vez. */
@RestController
@RequestMapping("/api/v1/exemplos")
class ExemploController {

    private final ExemploService exemplos;

    ExemploController(ExemploService exemplos) {
        this.exemplos = exemplos;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void adicionar(@AuthenticationPrincipal Long usuarioId) {
        exemplos.adicionar(usuarioId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remover(@AuthenticationPrincipal Long usuarioId) {
        exemplos.remover(usuarioId);
    }
}
