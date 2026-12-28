package br.com.financas.categoria;

import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Order(DadosDoUsuario.CADASTROS)
@Transactional
public class CategoriaService implements DadosDoUsuario {

    private final CategoriaRepository categorias;

    CategoriaService(CategoriaRepository categorias) {
        this.categorias = categorias;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar(Long usuarioId) {
        return categorias.findByUsuarioIdOrderByNomeNormalizado(usuarioId);
    }

    @Transactional(readOnly = true)
    public Categoria consultar(Long usuarioId, Long id) {
        return categorias.findByIdAndUsuarioId(id, usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
    }

    Categoria criar(Long usuarioId, CategoriaController.Pedido pedido) {
        Categoria categoria = new Categoria(usuarioId);
        categoria.preencher(pedido.nome(), pedido.tipo(), pedido.natureza(), pedido.peso());
        return gravar(categoria);
    }

    Categoria editar(Long usuarioId, Long id, CategoriaController.Pedido pedido) {
        Categoria categoria = consultar(usuarioId, id);
        categoria.preencher(pedido.nome(), pedido.tipo(), pedido.natureza(), pedido.peso());
        return gravar(categoria);
    }

    Categoria definirAtiva(Long usuarioId, Long id, boolean ativa) {
        Categoria categoria = consultar(usuarioId, id);
        categoria.definirAtiva(ativa);
        return categoria;
    }

    /** CAD-08: a chave estrangeira de quem usa a categoria é que impede a exclusão. */
    void excluir(Long usuarioId, Long id) {
        Categoria categoria = consultar(usuarioId, id);
        try {
            categorias.delete(categoria);
            categorias.flush();
        } catch (DataIntegrityViolationException e) {
            throw ErroDaApi.conflito(
                    "Esta categoria já foi usada e não pode ser excluída. Desative-a para deixar de usá-la.");
        }
    }

    @Override
    public void apagarDoUsuario(Long usuarioId) {
        categorias.apagarTodas(usuarioId);
    }

    /** O banco garante o nome único, inclusive com requisições ao mesmo tempo. */
    private Categoria gravar(Categoria categoria) {
        try {
            return categorias.saveAndFlush(categoria);
        } catch (DataIntegrityViolationException e) {
            throw ErroDaApi.conflitoNoCampo("nome", "Você já tem uma categoria com este nome. Use outro.");
        }
    }
}
