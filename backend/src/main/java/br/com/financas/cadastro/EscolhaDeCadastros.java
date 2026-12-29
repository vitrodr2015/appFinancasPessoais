package br.com.financas.cadastro;

import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.CategoriaRepository;
import br.com.financas.comum.ErroDaApi;
import br.com.financas.formapagamento.FormaPagamento;
import br.com.financas.formapagamento.FormaPagamentoRepository;
import org.springframework.stereotype.Component;

/**
 * A categoria e a forma escolhidas em lançamentos, fixos e parcelamentos. São procuradas só entre as do
 * usuário: a de outra pessoa é como se não existisse. A desativada vale apenas para quem já a usa, e a de exemplo para ninguém (RN14).
 */
@Component
public class EscolhaDeCadastros {

    private final CategoriaRepository categorias;
    private final FormaPagamentoRepository formas;

    EscolhaDeCadastros(CategoriaRepository categorias, FormaPagamentoRepository formas) {
        this.categorias = categorias;
        this.formas = formas;
    }

    /** {@code atual} é a que o registro já usa, ou {@code null} em registro novo. */
    public Categoria categoria(Long usuarioId, Long id, Categoria atual) {
        Categoria categoria = categorias.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> ErroDaApi.campoInvalido("categoriaId", "Escolha uma categoria da sua lista."));
        if (categoria.isExemplo()) {
            throw ErroDaApi.campoInvalido("categoriaId", "Esta categoria é de exemplo. Escolha uma categoria sua.");
        }
        boolean mesma = atual != null && atual.getId().equals(categoria.getId());
        if (!categoria.isAtiva() && !mesma) {
            throw ErroDaApi.campoInvalido("categoriaId",
                    "Esta categoria está desativada. Escolha outra ou reative-a.");
        }
        return categoria;
    }

    public FormaPagamento forma(Long usuarioId, Long id, FormaPagamento atual) {
        FormaPagamento forma = formas.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> ErroDaApi.campoInvalido("formaPagamentoId",
                        "Escolha uma forma de pagamento da sua lista."));
        if (forma.isExemplo()) {
            throw ErroDaApi.campoInvalido("formaPagamentoId",
                    "Esta forma de pagamento é de exemplo. Escolha uma sua.");
        }
        boolean mesma = atual != null && atual.getId().equals(forma.getId());
        if (!forma.isAtiva() && !mesma) {
            throw ErroDaApi.campoInvalido("formaPagamentoId",
                    "Esta forma de pagamento está desativada. Escolha outra ou reative-a.");
        }
        return forma;
    }
}
