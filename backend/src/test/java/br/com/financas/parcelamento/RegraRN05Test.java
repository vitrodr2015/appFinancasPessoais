package br.com.financas.parcelamento;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.lancamento.Substituicao;
import java.util.List;
import org.junit.jupiter.api.Test;

/** RN05: "Celular 7/12". */
class RegraRN05Test {

    @Test
    void lancamentoComADescricaoDaParcelaATroca() {
        String setima = Cronograma.descricao("Celular", 7, 12);
        assertThat(setima).isEqualTo("Celular 7/12");
        assertThat(new Substituicao(List.of("celular  7/12")).troca(setima)).isTrue();
        assertThat(new Substituicao(List.of("Celular 6/12")).troca(setima)).isFalse();
        assertThat(new Substituicao(List.of("Celular")).troca(setima)).isFalse();
    }
}
