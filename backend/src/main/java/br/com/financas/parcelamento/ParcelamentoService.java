package br.com.financas.parcelamento;

import br.com.financas.cadastro.EscolhaDeCadastros;
import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.TipoCategoria;
import br.com.financas.categoria.UsoDeCategoria;
import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import br.com.financas.comum.Nomes;
import br.com.financas.formapagamento.FormaPagamento;
import br.com.financas.lancamento.ItemAutomatico;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Order(DadosDoUsuario.MOVIMENTOS)
@Transactional
public class ParcelamentoService implements DadosDoUsuario, UsoDeCategoria {

    private final ParcelamentoRepository parcelamentos;
    private final EscolhaDeCadastros cadastros;
    private final Clock relogio;

    ParcelamentoService(ParcelamentoRepository parcelamentos, EscolhaDeCadastros cadastros, Clock relogio) {
        this.parcelamentos = parcelamentos;
        this.cadastros = cadastros;
        this.relogio = relogio;
    }

    /**
     * PAR-03: as parcelas que vencem no mês, pagas ou não, sem olhar os lançamentos. Quem retira as trocadas
     * (RN05) é quem monta o mês. Parcela atrasada continua só no mês dela (RN06).
     */
    @Transactional(readOnly = true)
    public List<ItemAutomatico> parcelasDoMes(Long usuarioId, YearMonth mes) {
        LocalDate hoje = LocalDate.now(relogio);
        return parcelamentos.doUsuario(usuarioId).stream()
                .flatMap(p -> {
                    Cronograma c = p.cronograma();
                    return c.parcelaNoMes(mes).stream().mapToObj(numero -> item(p, c, numero, mes, hoje));
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public Divida divida(Long usuarioId) {
        return Divida.de(parcelamentos.doUsuario(usuarioId).stream()
                .filter(p -> !p.isExemplo()) // RN14
                .map(Parcelamento::cronograma)
                .toList(), LocalDate.now(relogio));
    }

    /** VIS-12: as parcelas vencidas e não pagas até hoje (RN06), da mais antiga para a mais nova. */
    @Transactional(readOnly = true)
    public List<ParcelaAtrasada> atrasadas(Long usuarioId) {
        LocalDate hoje = LocalDate.now(relogio);
        return parcelamentos.doUsuario(usuarioId).stream()
                .filter(p -> !p.isExemplo()) // RN14
                .flatMap(p -> {
                    Cronograma c = p.cronograma();
                    return IntStream.rangeClosed(1, c.quantidade())
                            .filter(n -> c.atrasada(n, hoje))
                            .mapToObj(n -> new ParcelaAtrasada(p.getId(),
                                    Cronograma.descricao(p.getNome(), n, c.quantidade()), c.vencimento(n),
                                    c.valor()));
                })
                .sorted(Comparator.comparing(ParcelaAtrasada::vencimento))
                .toList();
    }

    @Transactional(readOnly = true)
    List<ParcelamentoDto> listar(Long usuarioId) {
        LocalDate hoje = LocalDate.now(relogio);
        return parcelamentos.doUsuario(usuarioId).stream()
                .sorted(Comparator.comparing((Parcelamento p) -> Nomes.comparavel(p.getNome())))
                .map(p -> ParcelamentoDto.de(p, hoje))
                .toList();
    }

    @Transactional(readOnly = true)
    ParcelamentoDto consultar(Long usuarioId, Long id) {
        return ParcelamentoDto.de(buscar(usuarioId, id), LocalDate.now(relogio));
    }

    ParcelamentoDto criar(Long usuarioId, ParcelamentoController.Pedido pedido) {
        return gravar(new Parcelamento(usuarioId), usuarioId, pedido);
    }

    ParcelamentoDto editar(Long usuarioId, Long id, ParcelamentoController.Pedido pedido) {
        return gravar(buscarProprio(usuarioId, id), usuarioId, pedido);
    }

    void excluir(Long usuarioId, Long id) {
        parcelamentos.delete(buscarProprio(usuarioId, id));
    }

    /** VIS-10: se o usuário já registrou algo aqui. Exemplo não conta. */
    @Transactional(readOnly = true)
    public boolean temRegistro(Long usuarioId) {
        return parcelamentos.existsByUsuarioIdAndExemploFalse(usuarioId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean usaCategoria(Long usuarioId, Long categoriaId) {
        return parcelamentos.existsByUsuarioIdAndCategoriaId(usuarioId, categoriaId);
    }

    @Override
    public void apagarDoUsuario(Long usuarioId) {
        parcelamentos.apagarTodos(usuarioId);
    }

    private Parcelamento buscar(Long usuarioId, Long id) {
        return parcelamentos.findByIdAndUsuarioId(id, usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
    }

    private Parcelamento buscarProprio(Long usuarioId, Long id) {
        Parcelamento contrato = buscar(usuarioId, id);
        if (contrato.isExemplo()) {
            throw ErroDaApi.registroDeExemplo();
        }
        return contrato;
    }

    private ParcelamentoDto gravar(Parcelamento contrato, Long usuarioId, ParcelamentoController.Pedido pedido) {
        if (pedido.jaPagas() > pedido.quantidade()) {
            throw ErroDaApi.campoInvalido("jaPagas", "As já pagas não podem passar do número de parcelas.");
        }
        Categoria categoria = cadastros.categoria(usuarioId, pedido.categoriaId(), contrato.getCategoria());
        if (categoria.getTipo() != TipoCategoria.DESPESA) {
            throw ErroDaApi.campoInvalido("categoriaId", "Escolha uma categoria de Despesa.");
        }
        FormaPagamento forma = cadastros.forma(usuarioId, pedido.formaPagamentoId(), contrato.getFormaPagamento());
        contrato.preencher(pedido.nome(), categoria, forma, new BigDecimal(pedido.valorParcela()).setScale(2),
                pedido.quantidade(), LocalDate.parse(pedido.data()), pedido.jaPagas());
        return ParcelamentoDto.de(parcelamentos.save(contrato), LocalDate.now(relogio));
    }

    private static ItemAutomatico item(Parcelamento p, Cronograma c, int numero, YearMonth mes, LocalDate hoje) {
        LocalDate vencimento = c.vencimento(numero);
        return new ItemAutomatico(ItemAutomatico.Origem.PARCELA, p.getId(),
                Cronograma.descricao(p.getNome(), numero, c.quantidade()), vencimento, p.getCategoria().getId(),
                p.getCategoria().getNome(), p.getFormaPagamento().getId(), p.getFormaPagamento().getNome(),
                p.getCategoria().getTipo(), c.valor(), c.cartao() == null ? null : vencimento, mes,
                c.atrasada(numero, hoje), p.isExemplo());
    }
}
