package br.com.financas.fixo;

import br.com.financas.cadastro.EscolhaDeCadastros;
import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.TipoCategoria;
import br.com.financas.categoria.UsoDeCategoria;
import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import br.com.financas.comum.Nomes;
import br.com.financas.formapagamento.FormaPagamento;
import br.com.financas.lancamento.ItemAutomatico;
import br.com.financas.lancamento.LancamentoService;
import br.com.financas.lancamento.Substituicao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Order(DadosDoUsuario.MOVIMENTOS)
@Transactional
public class FixoService implements DadosDoUsuario, UsoDeCategoria {

    private final FixoRepository fixos;
    private final EscolhaDeCadastros cadastros;
    private final LancamentoService lancamentos;

    FixoService(FixoRepository fixos, EscolhaDeCadastros cadastros, LancamentoService lancamentos) {
        this.fixos = fixos;
        this.cadastros = cadastros;
        this.lancamentos = lancamentos;
    }

    /**
     * As ocorrências que contam no mês (RN02 e RN03), sem olhar os lançamentos. Quem retira as trocadas
     * (RN04) é quem monta o mês.
     */
    @Transactional(readOnly = true)
    public List<ItemAutomatico> ocorrenciasDoMes(Long usuarioId, YearMonth mes) {
        return fixos.doUsuario(usuarioId).stream()
                .flatMap(fixo -> {
                    CalendarioDoFixo calendario = fixo.calendario();
                    return calendario.datasQueContamEm(mes).stream()
                            .map(data -> item(fixo, data, calendario.faturaVenceEm(data), mes));
                })
                .toList();
    }

    /** FIX-03: os fixos com a situação da ocorrência gerada no mês. */
    @Transactional(readOnly = true)
    List<FixoDto> listar(Long usuarioId, YearMonth mes) {
        Map<YearMonth, Substituicao> porMes = new HashMap<>();
        return fixos.doUsuario(usuarioId).stream()
                .sorted(Comparator.comparing((Fixo f) -> Nomes.comparavel(f.getNome())))
                .map(fixo -> {
                    CalendarioDoFixo calendario = fixo.calendario();
                    SituacaoNoMes situacao = calendario.situacao(mes, conta -> porMes
                            .computeIfAbsent(conta, m -> Substituicao.pelos(lancamentos.doMes(usuarioId, m)))
                            .troca(fixo.getNome()) && !fixo.isExemplo());
                    if (situacao == SituacaoNoMes.FORA_DO_PERIODO) {
                        return FixoDto.de(fixo, new FixoDto.NoMes(situacao, null, null, null));
                    }
                    LocalDate data = calendario.dataEm(mes);
                    return FixoDto.de(fixo, new FixoDto.NoMes(situacao, data, calendario.faturaVenceEm(data),
                            calendario.contaEm(data)));
                })
                .toList();
    }

    @Transactional(readOnly = true)
    FixoDto consultar(Long usuarioId, Long id) {
        return FixoDto.de(buscar(usuarioId, id), null);
    }

    FixoDto criar(Long usuarioId, FixoController.Pedido pedido) {
        return gravar(new Fixo(usuarioId), usuarioId, pedido);
    }

    FixoDto editar(Long usuarioId, Long id, FixoController.Pedido pedido) {
        return gravar(buscarProprio(usuarioId, id), usuarioId, pedido);
    }

    void excluir(Long usuarioId, Long id) {
        fixos.delete(buscarProprio(usuarioId, id));
    }

    /** VIS-10: se o usuário já registrou algo aqui. Exemplo não conta. */
    @Transactional(readOnly = true)
    public boolean temRegistro(Long usuarioId) {
        return fixos.existsByUsuarioIdAndExemploFalse(usuarioId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean usaCategoria(Long usuarioId, Long categoriaId) {
        return fixos.existsByUsuarioIdAndCategoriaId(usuarioId, categoriaId);
    }

    @Override
    public void apagarDoUsuario(Long usuarioId) {
        fixos.apagarTodos(usuarioId);
    }

    private Fixo buscar(Long usuarioId, Long id) {
        return fixos.findByIdAndUsuarioId(id, usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
    }

    private Fixo buscarProprio(Long usuarioId, Long id) {
        Fixo fixo = buscar(usuarioId, id);
        if (fixo.isExemplo()) {
            throw ErroDaApi.registroDeExemplo();
        }
        return fixo;
    }

    private FixoDto gravar(Fixo fixo, Long usuarioId, FixoController.Pedido pedido) {
        YearMonth inicio = YearMonth.parse(pedido.inicio());
        YearMonth fim = pedido.fim() == null ? null : YearMonth.parse(pedido.fim());
        if (fim != null && fim.isBefore(inicio)) {
            throw ErroDaApi.campoInvalido("fim", "O fim não pode ser antes do início. Deixe em branco se não acaba.");
        }
        Categoria categoria = cadastros.categoria(usuarioId, pedido.categoriaId(), fixo.getCategoria());
        if (categoria.getTipo() != TipoCategoria.RECEITA && categoria.getTipo() != TipoCategoria.DESPESA) {
            throw ErroDaApi.campoInvalido("categoriaId", "Escolha uma categoria de Receita ou de Despesa.");
        }
        FormaPagamento forma = cadastros.forma(usuarioId, pedido.formaPagamentoId(), fixo.getFormaPagamento());
        fixo.preencher(pedido.nome(), categoria, forma, new BigDecimal(pedido.valor()).setScale(2), pedido.dia(),
                inicio, fim);
        return FixoDto.de(fixos.save(fixo), null);
    }

    private static ItemAutomatico item(Fixo f, LocalDate data, LocalDate faturaVenceEm, YearMonth contaEm) {
        return new ItemAutomatico(ItemAutomatico.Origem.FIXO, f.getId(), f.getNome(), data, f.getCategoria().getId(),
                f.getCategoria().getNome(), f.getFormaPagamento().getId(), f.getFormaPagamento().getNome(),
                f.getCategoria().getTipo(), f.getValor(), faturaVenceEm, contaEm, false, f.isExemplo());
    }
}
