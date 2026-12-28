package br.com.financas.categoria;

import br.com.financas.comum.Nomes;
import br.com.financas.comum.Situacao;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categorias")
class CategoriaController {

    private static final String PESO_INVALIDO = "O peso deve ser um número inteiro de 0 a 1000.";

    record Pedido(
            @NotBlank(message = "Informe o nome.")
            @Size(max = 60, message = "O nome pode ter no máximo 60 caracteres.")
            String nome,
            @NotNull(message = "Escolha o tipo.") TipoCategoria tipo,
            @NotNull(message = "Escolha a natureza.") Natureza natureza,
            @Min(value = 0, message = PESO_INVALIDO) @Max(value = 1000, message = PESO_INVALIDO) Integer peso) {

        Pedido {
            nome = Nomes.limpar(nome);
        }
    }

    private final CategoriaService categorias;

    CategoriaController(CategoriaService categorias) {
        this.categorias = categorias;
    }

    @GetMapping
    List<Categoria> listar(@AuthenticationPrincipal Long usuarioId) {
        return categorias.listar(usuarioId);
    }

    @GetMapping("/{id}")
    Categoria consultar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        return categorias.consultar(usuarioId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Categoria criar(@AuthenticationPrincipal Long usuarioId, @Valid @RequestBody Pedido pedido) {
        return categorias.criar(usuarioId, pedido);
    }

    @PutMapping("/{id}")
    Categoria editar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id,
            @Valid @RequestBody Pedido pedido) {
        return categorias.editar(usuarioId, id, pedido);
    }

    @PatchMapping("/{id}/situacao")
    Categoria situacao(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id,
            @Valid @RequestBody Situacao pedido) {
        return categorias.definirAtiva(usuarioId, id, pedido.ativa());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        categorias.excluir(usuarioId, id);
    }
}
