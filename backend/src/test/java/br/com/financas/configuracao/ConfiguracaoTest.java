package br.com.financas.configuracao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeIntegracao;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** CAD-05, CAD-06 e RT03. */
class ConfiguracaoTest extends TesteDeIntegracao {

    private static final String URL = "/api/v1/configuracoes";

    @Test
    void usuarioNovoTemOsPadroes() {
        var r = get(URL, novaPessoa());
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.corpo().path("limiteAtencao").asInt()).isEqualTo(85);
        assertThat(r.corpo().path("anoInicial").asInt()).isEqualTo(2027);
        var meses = r.corpo().path("meses");
        assertThat(meses.size()).isEqualTo(36);
        assertThat(meses.get(0).path("valor").asString()).isEqualTo("2027-01");
        assertThat(meses.get(0).path("rotulo").asString()).isEqualTo("janeiro de 2027");
        assertThat(meses.get(35).path("valor").asString()).isEqualTo("2029-12");
    }

    /** O ano vem do relógio no fuso do app: 01:00 UTC de 1º de janeiro ainda é 31 de dezembro no Brasil. */
    @Test
    void anoInicialUsaODiaNoBrasilENaoAndaSozinho() {
        relogio.fixar(Instant.parse("2028-01-01T01:00:00Z"));
        var ana = novaPessoa();
        assertThat(get(URL, ana).corpo().path("anoInicial").asInt()).isEqualTo(2027);
        relogio.fixar(Instant.parse("2028-01-01T04:00:00Z"));
        var bruno = novaPessoa();
        assertThat(get(URL, bruno).corpo().path("anoInicial").asInt()).isEqualTo(2028);
    }

    @Test
    void salvaSomenteAsDoProprioUsuario() {
        var ana = novaPessoa();
        var bruno = novaPessoa();
        var r = put(URL, bruno, Map.of("limiteAtencao", 70, "anoInicial", 2030, "usuarioId", ana.id()));
        assertThat(r.status()).isEqualTo(200);
        assertThat(get(URL, bruno).corpo().path("limiteAtencao").asInt()).isEqualTo(70);
        assertThat(get(URL, bruno).corpo().path("meses").get(0).path("valor").asString()).isEqualTo("2030-01");
        assertThat(get(URL, ana).corpo().path("limiteAtencao").asInt()).isEqualTo(85);
        assertThat(get(URL, ana).corpo().path("anoInicial").asInt()).isEqualTo(2027);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "limiteAtencao|0", "limiteAtencao|-5", "limiteAtencao|101", "limiteAtencao|\"abc\"", "limiteAtencao|85.5",
        "limiteAtencao|null", "anoInicial|0", "anoInicial|99999", "anoInicial|1999", "anoInicial|2101",
        "anoInicial|\"\"", "anoInicial|null"})
    void valorInvalidoDa400ENadaMuda(String campo, String valor) {
        var ana = novaPessoa();
        String limite = campo.equals("limiteAtencao") ? valor : "50";
        String ano = campo.equals("anoInicial") ? valor : "2030";
        var r = put(URL, ana, "{\"limiteAtencao\":" + limite + ",\"anoInicial\":" + ano + "}");
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo(campo)).isNotBlank();
        assertThat(get(URL, ana).corpo().path("limiteAtencao").asInt()).isEqualTo(85);
    }

    @ParameterizedTest
    @CsvSource({"1,2000", "100,2100"})
    void aceitaOsExtremos(int limite, int ano) {
        assertThat(put(URL, novaPessoa(), Map.of("limiteAtencao", limite, "anoInicial", ano)).status())
                .isEqualTo(200);
    }
}
