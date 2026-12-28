package br.com.financas.formapagamento;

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
public class FormaPagamentoService implements DadosDoUsuario {

    private final FormaPagamentoRepository formas;

    FormaPagamentoService(FormaPagamentoRepository formas) {
        this.formas = formas;
    }

    @Transactional(readOnly = true)
    public List<FormaPagamento> listar(Long usuarioId) {
        return formas.findByUsuarioIdOrderByNomeNormalizado(usuarioId);
    }

    @Transactional(readOnly = true)
    public FormaPagamento consultar(Long usuarioId, Long id) {
        return formas.findByIdAndUsuarioId(id, usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
    }

    FormaPagamento criar(Long usuarioId, String nome) {
        FormaPagamento forma = new FormaPagamento(usuarioId);
        forma.renomear(nome);
        return gravar(forma);
    }

    FormaPagamento editar(Long usuarioId, Long id, String nome) {
        FormaPagamento forma = consultar(usuarioId, id);
        forma.renomear(nome);
        return gravar(forma);
    }

    FormaPagamento definirAtiva(Long usuarioId, Long id, boolean ativa) {
        FormaPagamento forma = consultar(usuarioId, id);
        forma.definirAtiva(ativa);
        return forma;
    }

    /** CAD-08: a chave estrangeira de quem usa a forma é que impede a exclusão. */
    void excluir(Long usuarioId, Long id) {
        FormaPagamento forma = consultar(usuarioId, id);
        try {
            formas.delete(forma);
            formas.flush();
        } catch (DataIntegrityViolationException e) {
            throw ErroDaApi.conflito(
                    "Esta forma de pagamento já foi usada e não pode ser excluída. "
                            + "Desative-a para deixar de usá-la.");
        }
    }

    @Override
    public void apagarDoUsuario(Long usuarioId) {
        formas.apagarTodas(usuarioId);
    }

    private FormaPagamento gravar(FormaPagamento forma) {
        try {
            return formas.saveAndFlush(forma);
        } catch (DataIntegrityViolationException e) {
            throw ErroDaApi.conflitoNoCampo("nome",
                    "Você já tem uma forma de pagamento com este nome. Use outro.");
        }
    }
}
