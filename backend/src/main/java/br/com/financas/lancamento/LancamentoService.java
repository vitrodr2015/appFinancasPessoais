package br.com.financas.lancamento;

import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.CategoriaRepository;
import br.com.financas.categoria.UsoDeCategoria;
import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import br.com.financas.fatura.RegraDeFatura;
import br.com.financas.formapagamento.FormaPagamento;
import br.com.financas.formapagamento.FormaPagamentoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Order(DadosDoUsuario.MOVIMENTOS)
@Transactional
public class LancamentoService implements DadosDoUsuario, UsoDeCategoria {

    private final LancamentoRepository lancamentos;
    private final CategoriaRepository categorias;
    private final FormaPagamentoRepository formas;

    LancamentoService(LancamentoRepository lancamentos, CategoriaRepository categorias,
            FormaPagamentoRepository formas) {
        this.lancamentos = lancamentos;
        this.categorias = categorias;
        this.formas = formas;
    }

    /**
     * Os lançamentos que contam no mês, mais novos primeiro. É o único lugar que define o que entra no mês:
     * no cartão, o vencimento da fatura (RN02); fora dele, a data. Por isso a busca começa meses antes.
     */
    @Transactional(readOnly = true)
    public List<LancamentoDto> doMes(Long usuarioId, YearMonth mes) {
        LocalDate inicio = mes.minusMonths(RegraDeFatura.MESES_DE_DEFASAGEM).atDay(1);
        return lancamentos.entreDatas(usuarioId, inicio, mes.atEndOfMonth()).stream()
                .map(LancamentoDto::de)
                .filter(l -> l.contaEm().equals(mes))
                .toList();
    }

    @Transactional(readOnly = true)
    LancamentoDto consultar(Long usuarioId, Long id) {
        return LancamentoDto.de(buscar(usuarioId, id));
    }

    LancamentoDto criar(Long usuarioId, LancamentoController.Pedido pedido) {
        return gravar(new Lancamento(usuarioId), usuarioId, pedido);
    }

    LancamentoDto editar(Long usuarioId, Long id, LancamentoController.Pedido pedido) {
        return gravar(buscar(usuarioId, id), usuarioId, pedido);
    }

    void excluir(Long usuarioId, Long id) {
        lancamentos.delete(buscar(usuarioId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean usaCategoria(Long usuarioId, Long categoriaId) {
        return lancamentos.existsByUsuarioIdAndCategoriaId(usuarioId, categoriaId);
    }

    @Override
    public void apagarDoUsuario(Long usuarioId) {
        lancamentos.apagarTodos(usuarioId);
    }

    private Lancamento buscar(Long usuarioId, Long id) {
        return lancamentos.findByIdAndUsuarioId(id, usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
    }

    private LancamentoDto gravar(Lancamento lancamento, Long usuarioId, LancamentoController.Pedido pedido) {
        // categoria e forma são procuradas entre as do usuário: a de outra pessoa é como se não existisse
        Categoria categoria = categorias.findByIdAndUsuarioId(pedido.categoriaId(), usuarioId)
                .orElseThrow(() -> ErroDaApi.campoInvalido("categoriaId", "Escolha uma categoria da sua lista."));
        boolean mesmaCategoria = lancamento.getCategoria() != null
                && lancamento.getCategoria().getId().equals(categoria.getId());
        if (!categoria.isAtiva() && !mesmaCategoria) {
            throw ErroDaApi.campoInvalido("categoriaId",
                    "Esta categoria está desativada. Escolha outra ou reative-a.");
        }
        FormaPagamento forma = formas.findByIdAndUsuarioId(pedido.formaPagamentoId(), usuarioId)
                .orElseThrow(() -> ErroDaApi.campoInvalido("formaPagamentoId",
                        "Escolha uma forma de pagamento da sua lista."));
        boolean mesmaForma = lancamento.getFormaPagamento() != null
                && lancamento.getFormaPagamento().getId().equals(forma.getId());
        if (!forma.isAtiva() && !mesmaForma) {
            throw ErroDaApi.campoInvalido("formaPagamentoId",
                    "Esta forma de pagamento está desativada. Escolha outra ou reative-a.");
        }
        lancamento.classificar(categoria);
        lancamento.pagarCom(forma);
        // o pedido já foi validado: no máximo 2 casas, então setScale nunca arredonda
        lancamento.preencher(LocalDate.parse(pedido.data()), pedido.descricao(),
                new BigDecimal(pedido.valor()).setScale(2), pedido.observacao());
        return LancamentoDto.de(lancamentos.save(lancamento));
    }
}
