package br.com.financas.comum;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Mesma comparação de RN04: ignora maiúsculas, acentos e espaços extras. */
class NomesTest {

    @ParameterizedTest
    @ValueSource(strings = {"agua", " ÁGUA ", "Água", "a\u0301gua", "Á\u200Bgua", "\u00A0água\t"})
    void variacoesDeAguaSaoOMesmoNome(String nome) {
        assertThat(Nomes.comparavel(nome)).isEqualTo(Nomes.comparavel("Água"));
    }

    @Test
    void espacosDuplosNoMeioNaoDiferenciam() {
        assertThat(Nomes.comparavel("Conta  de \u00A0 Luz")).isEqualTo("conta de luz");
    }

    @Test
    void nomesDiferentesContinuamDiferentes() {
        assertThat(Nomes.comparavel("Água")).isNotEqualTo(Nomes.comparavel("Águas"));
        assertThat(Nomes.comparavel("Contadeluz")).isNotEqualTo(Nomes.comparavel("Conta de luz"));
    }

    @Test
    void limparPreservaAcentosEMaiusculas() {
        assertThat(Nomes.limpar("  Conta \n de   Água\u0000 ")).isEqualTo("Conta de Água");
    }

    @Test
    void nomeSemCaractereVisivelFicaVazio() {
        assertThat(Nomes.limpar(" \u200B\u00A0 ")).isEmpty();
        assertThat(Nomes.limpar(null)).isNull();
    }
}
