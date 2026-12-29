package br.com.financas.meta;

import br.com.financas.cadastro.EscolhaDeCadastros;
import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.TipoCategoria;
import br.com.financas.categoria.UsoDeCategoria;
import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** As metas alteradas à mão. O cálculo do mês fica em {@link OrcamentoService}. */
@Service
@Order(DadosDoUsuario.MOVIMENTOS)
@Transactional
public class MetaService implements DadosDoUsuario, UsoDeCategoria {

    private final MetaRepository metas;
    private final EscolhaDeCadastros cadastros;

    MetaService(MetaRepository metas, EscolhaDeCadastros cadastros) {
        this.metas = metas;
        this.cadastros = cadastros;
    }

    /** Valor de cada categoria com meta alterada no mês. */
    @Transactional(readOnly = true)
    Map<Long, BigDecimal> editadas(Long usuarioId, YearMonth mes) {
        return metas.findByUsuarioIdAndAnoAndMes(usuarioId, mes.getYear(), mes.getMonthValue()).stream()
                .collect(Collectors.toMap(m -> m.getCategoria().getId(), MetaCategoria::getValor));
    }

    void alterar(Long usuarioId, Long categoriaId, YearMonth mes, BigDecimal valor) {
        MetaCategoria atual = buscar(usuarioId, categoriaId, mes).orElse(null);
        // a desativada só aceita mudar a meta que já tinha
        Categoria categoria = cadastros.categoria(usuarioId, categoriaId, atual == null ? null : atual.getCategoria());
        if (categoria.getTipo() != TipoCategoria.DESPESA) {
            throw ErroDaApi.campoInvalido("categoriaId", "Escolha uma categoria de Despesa.");
        }
        MetaCategoria meta = atual == null ? new MetaCategoria(usuarioId, categoria, mes) : atual;
        meta.definirValor(valor);
        metas.save(meta);
    }

    /** Volta à sugerida. */
    void apagar(Long usuarioId, Long categoriaId, YearMonth mes) {
        metas.delete(buscar(usuarioId, categoriaId, mes).orElseThrow(ErroDaApi::naoEncontrado));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean usaCategoria(Long usuarioId, Long categoriaId) {
        return metas.existsByUsuarioIdAndCategoriaId(usuarioId, categoriaId);
    }

    @Override
    public void apagarDoUsuario(Long usuarioId) {
        metas.apagarTodas(usuarioId);
    }

    private Optional<MetaCategoria> buscar(Long usuarioId, Long categoriaId, YearMonth mes) {
        return metas.findByUsuarioIdAndCategoriaIdAndAnoAndMes(usuarioId, categoriaId, mes.getYear(),
                mes.getMonthValue());
    }
}
