package br.com.financas.lancamento;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** RN04: fixo "Água" e lançamento "agua". */
class RegraRN04Test {

    @ParameterizedTest
    @ValueSource(strings = {"agua", "Água", "  ÁGUA  ", "aGuA"})
    void trocaIgnorandoMaiusculasAcentosEEspacos(String descricao) {
        assertThat(new Substituicao(List.of(descricao)).troca("Água")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Água mineral", "Agu", "Á gua"})
    void nomeDiferenteNaoTroca(String descricao) {
        assertThat(new Substituicao(List.of(descricao)).troca("Água")).isFalse();
    }
}
