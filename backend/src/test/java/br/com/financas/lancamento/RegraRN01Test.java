package br.com.financas.lancamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.TipoCategoria;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** RN01: o tipo do lançamento vem da categoria. */
class RegraRN01Test {

    @ParameterizedTest
    @EnumSource(TipoCategoria.class)
    void oTipoVemDaCategoria(TipoCategoria tipo) {
        // exemplo do documento: categoria "Mercado", do tipo Despesa, gera uma despesa
        Categoria mercado = mock(Categoria.class);
        when(mercado.getTipo()).thenReturn(tipo);
        Lancamento lancamento = new Lancamento(1L);
        lancamento.classificar(mercado);
        assertThat(lancamento.getTipo()).isEqualTo(tipo);
    }
}
