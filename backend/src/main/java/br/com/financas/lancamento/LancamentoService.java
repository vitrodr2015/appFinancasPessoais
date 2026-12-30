package br.com.financas.lancamento;

import br.com.financas.cadastro.EscolhaDeCadastros;
import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.UsoDeCategoria;
import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import br.com.financas.fatura.RegraDeFatura;
import br.com.financas.formapagamento.FormaPagamento;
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
    private final EscolhaDeCadastros cadastros;

    LancamentoService(LancamentoRepository lancamentos, EscolhaDeCadastros cadastros) {
        this.lancamentos = lancamentos;
        this.cadastros = cadastros;
    }

    /**
     * Os lançamentos que contam no mês, mais novos primeiro, inclusive os de exemplo (quem faz contas os separa). É o único lugar que define quais entram:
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

    /** CON-04: os lançamentos de Guardar e Retirar que contam até o fim do mês. */
    @Transactional(readOnly = true)
    public List<LancamentoDto> daReservaAte(Long usuarioId, YearMonth mes) {
        // nada conta antes da própria data, então a busca pode parar no fim do mês
        return lancamentos.daReservaAte(usuarioId, mes.atEndOfMonth()).stream()
                .map(LancamentoDto::de)
                .filter(l -> !l.exemplo() && !l.contaEm().isAfter(mes))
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
        return gravar(buscarProprio(usuarioId, id), usuarioId, pedido);
    }

    void excluir(Long usuarioId, Long id) {
        lancamentos.delete(buscarProprio(usuarioId, id));
    }

    /** VIS-10: se o usuário já registrou algo aqui. Exemplo não conta. */
    @Transactional(readOnly = true)
    public boolean temRegistro(Long usuarioId) {
        return lancamentos.existsByUsuarioIdAndExemploFalse(usuarioId);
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

    /** O que o usuário pode alterar: os exemplos ficam de fora (RN14). */
    private Lancamento buscarProprio(Long usuarioId, Long id) {
        Lancamento lancamento = buscar(usuarioId, id);
        if (lancamento.isExemplo()) {
            throw ErroDaApi.registroDeExemplo();
        }
        return lancamento;
    }

    private LancamentoDto gravar(Lancamento lancamento, Long usuarioId, LancamentoController.Pedido pedido) {
        Categoria categoria = cadastros.categoria(usuarioId, pedido.categoriaId(), lancamento.getCategoria());
        FormaPagamento forma = cadastros.forma(usuarioId, pedido.formaPagamentoId(), lancamento.getFormaPagamento());
        lancamento.classificar(categoria);
        lancamento.pagarCom(forma);
        // o pedido já foi validado: no máximo 2 casas, então setScale nunca arredonda
        lancamento.preencher(LocalDate.parse(pedido.data()), pedido.descricao(),
                new BigDecimal(pedido.valor()).setScale(2), pedido.observacao());
        return LancamentoDto.de(lancamentos.save(lancamento));
    }
}
