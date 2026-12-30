package br.com.financas.categoria;

import br.com.financas.auth.UsuarioCriado;
import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Order(DadosDoUsuario.CADASTROS)
@Transactional
public class CategoriaService implements DadosDoUsuario {

    private final CategoriaRepository categorias;

    private final List<UsoDeCategoria> usos;

    CategoriaService(CategoriaRepository categorias, List<UsoDeCategoria> usos) {
        this.categorias = categorias;
        this.usos = usos;
    }

    private record Pronta(String nome, TipoCategoria tipo, Natureza natureza) {
    }

    /** CAD-09: o que quase todo mundo usa. */
    private static final List<Pronta> PRONTAS = List.of(
            new Pronta("Moradia", TipoCategoria.DESPESA, Natureza.FIXA),
            new Pronta("Água", TipoCategoria.DESPESA, Natureza.FIXA),
            new Pronta("Luz", TipoCategoria.DESPESA, Natureza.FIXA),
            new Pronta("Internet e telefone", TipoCategoria.DESPESA, Natureza.FIXA),
            new Pronta("Alimentação", TipoCategoria.DESPESA, Natureza.VARIAVEL),
            new Pronta("Transporte", TipoCategoria.DESPESA, Natureza.VARIAVEL),
            new Pronta("Saúde", TipoCategoria.DESPESA, Natureza.VARIAVEL),
            new Pronta("Educação", TipoCategoria.DESPESA, Natureza.VARIAVEL),
            new Pronta("Lazer", TipoCategoria.DESPESA, Natureza.VARIAVEL),
            new Pronta("Outros", TipoCategoria.DESPESA, Natureza.VARIAVEL),
            new Pronta("Salário", TipoCategoria.RECEITA, Natureza.FIXA),
            new Pronta("Outras receitas", TipoCategoria.RECEITA, Natureza.VARIAVEL),
            new Pronta("Guardar na reserva", TipoCategoria.GUARDAR, Natureza.VARIAVEL),
            new Pronta("Retirar da reserva", TipoCategoria.RETIRAR, Natureza.VARIAVEL));

    /** Roda dentro da transação do cadastro: ou a conta nasce com a lista inteira, ou não nasce. */
    @EventListener
    void criarProntas(UsuarioCriado evento) {
        for (Pronta pronta : PRONTAS) {
            Categoria categoria = new Categoria(evento.usuarioId());
            categoria.preencher(pronta.nome(), pronta.tipo(), pronta.natureza(), null);
            categorias.save(categoria);
        }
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
        Categoria categoria = categorias.travar(id, usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
        recusarExemplo(categoria);
        // mudar o tipo de uma categoria usada reescreveria o histórico (RN01)
        if (pedido.tipo() != categoria.getTipo() && usos.stream().anyMatch(u -> u.usaCategoria(usuarioId, id))) {
            throw ErroDaApi.conflitoNoCampo("tipo",
                    "Esta categoria já foi usada e o tipo não pode mudar. Crie outra categoria com o tipo desejado.");
        }
        categoria.preencher(pedido.nome(), pedido.tipo(), pedido.natureza(), pedido.peso());
        return gravar(categoria);
    }

    Categoria definirAtiva(Long usuarioId, Long id, boolean ativa) {
        Categoria categoria = consultar(usuarioId, id);
        recusarExemplo(categoria);
        categoria.definirAtiva(ativa);
        return categoria;
    }

    /** CAD-08: a chave estrangeira de quem usa a categoria é que impede a exclusão. */
    void excluir(Long usuarioId, Long id) {
        Categoria categoria = consultar(usuarioId, id);
        recusarExemplo(categoria);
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

    private static void recusarExemplo(Categoria categoria) {
        if (categoria.isExemplo()) {
            throw ErroDaApi.registroDeExemplo();
        }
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
