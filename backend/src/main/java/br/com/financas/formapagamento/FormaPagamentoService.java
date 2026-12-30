package br.com.financas.formapagamento;

import br.com.financas.auth.UsuarioCriado;
import br.com.financas.auth.UsuarioRepository;
import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Order(DadosDoUsuario.CADASTROS)
@Transactional
public class FormaPagamentoService implements DadosDoUsuario {

    /** CAD-03: os desativados também contam. */
    static final int MAXIMO_DE_CARTOES = 5;

    private final FormaPagamentoRepository formas;
    private final UsuarioRepository usuarios;

    FormaPagamentoService(FormaPagamentoRepository formas, UsuarioRepository usuarios) {
        this.formas = formas;
        this.usuarios = usuarios;
    }

    /** CAD-09: criadas na transação do cadastro, como as categorias prontas. */
    @EventListener
    void criarProntas(UsuarioCriado evento) {
        for (String nome : List.of("Dinheiro", "Pix")) {
            FormaPagamento forma = new FormaPagamento(evento.usuarioId());
            forma.renomear(nome);
            formas.save(forma);
        }
    }

    @Transactional(readOnly = true)
    public List<FormaPagamento> listar(Long usuarioId) {
        return formas.findByUsuarioIdOrderByNomeNormalizado(usuarioId);
    }

    @Transactional(readOnly = true)
    public FormaPagamento consultar(Long usuarioId, Long id) {
        return formas.findByIdAndUsuarioId(id, usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
    }

    FormaPagamento criar(Long usuarioId, FormaPagamentoController.Pedido pedido) {
        prepararCartao(usuarioId, pedido);
        return preencherEGravar(new FormaPagamento(usuarioId), usuarioId, pedido);
    }

    FormaPagamento editar(Long usuarioId, Long id, FormaPagamentoController.Pedido pedido) {
        prepararCartao(usuarioId, pedido);
        return preencherEGravar(consultarPropria(usuarioId, id), usuarioId, pedido);
    }

    FormaPagamento definirAtiva(Long usuarioId, Long id, boolean ativa) {
        FormaPagamento forma = consultarPropria(usuarioId, id);
        forma.definirAtiva(ativa);
        return forma;
    }

    /** CAD-08: a chave estrangeira de quem usa a forma é que impede a exclusão. */
    void excluir(Long usuarioId, Long id) {
        FormaPagamento forma = consultarPropria(usuarioId, id);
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

    /**
     * Confere os dias e trava o usuário até o fim da transação, para duas criações ao mesmo tempo não
     * passarem do limite. Precisa ser a primeira leitura: assim a contagem enxerga o que os outros gravaram.
     */
    private void prepararCartao(Long usuarioId, FormaPagamentoController.Pedido pedido) {
        if (!Boolean.TRUE.equals(pedido.cartao())) {
            return;
        }
        Map<String, String> erros = new LinkedHashMap<>();
        if (!diaValido(pedido.diaFechamento())) {
            erros.put("diaFechamento", "Informe o dia do fechamento, de 1 a 31.");
        }
        if (!diaValido(pedido.diaVencimento())) {
            erros.put("diaVencimento", "Informe o dia do vencimento, de 1 a 31.");
        }
        if (!erros.isEmpty()) {
            throw new ErroDaApi(HttpStatus.BAD_REQUEST, "Corrija os campos indicados.", erros);
        }
        usuarios.travar(usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
    }

    private FormaPagamento consultarPropria(Long usuarioId, Long id) {
        FormaPagamento forma = consultar(usuarioId, id);
        if (forma.isExemplo()) {
            throw ErroDaApi.registroDeExemplo();
        }
        return forma;
    }

    private static boolean diaValido(Integer dia) {
        return dia != null && dia >= 1 && dia <= 31;
    }

    /** Sem o campo {@code cartao}, o cadastro continua como está: só o nome muda. */
    private FormaPagamento preencherEGravar(FormaPagamento forma, Long usuarioId,
            FormaPagamentoController.Pedido pedido) {
        if (Boolean.TRUE.equals(pedido.cartao())) {
            if (!forma.isCartao() && formas.countByUsuarioIdAndCartaoTrueAndExemploFalse(usuarioId) >= MAXIMO_DE_CARTOES) {
                throw ErroDaApi.conflitoNoCampo("cartao", "Você já tem " + MAXIMO_DE_CARTOES
                        + " cartões, contando os desativados. Exclua um sem uso ou edite um dos que existem.");
            }
            forma.tornarCartao(pedido.diaFechamento(), pedido.diaVencimento());
        } else if (Boolean.FALSE.equals(pedido.cartao())) {
            forma.tornarComum();
        }
        forma.renomear(pedido.nome());
        return gravar(forma);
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
