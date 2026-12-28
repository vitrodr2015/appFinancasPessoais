package br.com.financas.painel;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteComLancamentos;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** VIS-01, VIS-02 (RN07 e RN08), VIS-08 e RT03. */
class PainelTest extends TesteComLancamentos {

    private static final String PAINEL = "/api/v1/painel";
    private static final String MESES = "/api/v1/meses";

    private void valores(Resposta r, String receitas, String despesas, String saldo, String reserva) {
        assertThat(r.status()).as(r.texto()).isEqualTo(200);
        assertThat(r.corpo().path("receitas").asString()).isEqualTo(receitas);
        assertThat(r.corpo().path("despesas").asString()).isEqualTo(despesas);
        assertThat(r.corpo().path("saldo").asString()).isEqualTo(saldo);
        assertThat(r.corpo().path("reservaDoMes").asString()).isEqualTo(reserva);
    }

    @Test
    void totaisSeguemRN07eRN08() {
        var ana = novaPessoa();
        long pix = forma(ana, "Pix");
        lancar(ana, "2027-03-01", categoria(ana, "Salário", "RECEITA"), pix, "5000");
        lancar(ana, "2027-03-02", categoria(ana, "Mercado", "DESPESA"), pix, "3200");
        long guardar = categoria(ana, "Guardei", "GUARDAR");
        lancar(ana, "2027-03-03", guardar, pix, "500");
        lancar(ana, "2027-03-31", categoria(ana, "Retirei", "RETIRAR"), pix, "100");
        lancar(ana, "2027-04-01", guardar, pix, "500");
        lancar(ana, "2027-05-01", categoria(ana, "Saque", "RETIRAR"), pix, "70");

        var marco = get(PAINEL + "?mes=2027-03", ana);
        valores(marco, "5000.00", "3200.00", "1400.00", "400.00");
        assertThat(marco.corpo().path("guardado").asString()).isEqualTo("500.00");
        assertThat(marco.corpo().path("retirado").asString()).isEqualTo("100.00");
        valores(get(PAINEL + "?mes=2027-04", ana), "0.00", "0.00", "-500.00", "500.00");
        valores(get(PAINEL + "?mes=2027-05", ana), "0.00", "0.00", "70.00", "-70.00");
        valores(get(PAINEL + "?mes=2027-06", ana), "0.00", "0.00", "0.00", "0.00");
    }

    @Test
    void recentesSaoOsCincoMaisNovosDoMes() {
        var ana = novaPessoa();
        long pix = forma(ana, "Pix");
        long mercado = categoria(ana, "Mercado", "DESPESA");
        for (String dia : new String[] {"05", "20", "01", "15", "10", "28", "15"}) {
            lancar(ana, "2027-03-" + dia, mercado, pix, "1." + dia);
        }
        lancar(ana, "2027-04-01", mercado, pix, "9.00");
        var r = get(PAINEL, ana).corpo();
        assertThat(r.path("mes").asString()).isEqualTo("2027-03");
        assertThat(r.path("quantidade").asInt()).isEqualTo(7);
        var recentes = r.path("recentes");
        assertThat(recentes.size()).isEqualTo(5);
        assertThat(recentes.valueStream().map(n -> n.path("data").asString().substring(8)))
                .containsExactly("28", "20", "15", "15", "10");
        assertThat(recentes.get(2).path("id").asLong()).isGreaterThan(recentes.get(3).path("id").asLong());
    }

    @Test
    void semMesUsaOAtualNoFusoDoApp() {
        var ana = novaPessoa();
        // 01:00 UTC de 1º de janeiro ainda é 31 de dezembro no Brasil
        relogio.fixar(Instant.parse("2028-01-01T01:00:00Z"));
        var token = post("/api/v1/auth/entrar", null, Map.of("email", ana.email(), "senha", SENHA))
                .corpo().path("token").asString();
        var logada = new Pessoa(ana.id(), ana.email(), token);
        assertThat(get(PAINEL, logada).corpo().path("mes").asString()).isEqualTo("2027-12");
        assertThat(get(LANCAMENTOS, logada).corpo().path("mes").asString()).isEqualTo("2027-12");
        var meses = get(MESES, logada).corpo();
        assertThat(meses.path("hoje").asString()).isEqualTo("2027-12-31");
        assertThat(meses.path("atual").asString()).isEqualTo("2027-12");
    }

    @Test
    void listaTemOs36MesesEOAtualMesmoForaDela() {
        var ana = novaPessoa();
        var padrao = get(MESES, ana).corpo();
        assertThat(padrao.path("atual").asString()).isEqualTo("2027-03");
        assertThat(padrao.path("meses").size()).isEqualTo(36);

        put("/api/v1/configuracoes", ana, Map.of("limiteAtencao", 85, "anoInicial", 2030));
        var fora = get(MESES, ana).corpo().path("meses");
        assertThat(fora.size()).isEqualTo(37);
        assertThat(fora.get(0).path("valor").asString()).isEqualTo("2027-03");
        assertThat(fora.get(0).path("rotulo").asString()).isEqualTo("março de 2027");
        assertThat(fora.get(1).path("valor").asString()).isEqualTo("2030-01");

        put("/api/v1/configuracoes", ana, Map.of("limiteAtencao", 85, "anoInicial", 2000));
        var depois = get(MESES, ana).corpo().path("meses");
        assertThat(depois.get(36).path("valor").asString()).isEqualTo("2027-03");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "2027", "2027-13", "2027-00", "2027-3", "abc", "1999-12", "2103-01",
        "999999999-01", "2027-03-01"})
    void mesInvalidoDa400(String mes) {
        var ana = novaPessoa();
        for (String url : new String[] {PAINEL, LANCAMENTOS}) {
            var r = get(url + "?mes=" + mes, ana);
            assertThat(r.status()).as(url).isEqualTo(400);
            assertThat(r.campo("mes")).isNotBlank();
        }
    }

    @Test
    void semAutenticacaoDa401() {
        assertThat(get(PAINEL, null).status()).isEqualTo(401);
        assertThat(get(MESES, null).status()).isEqualTo(401);
    }

    @Test
    void naoMostraNadaDeOutroUsuario() {
        var ana = novaPessoa();
        lancar(ana, "2027-03-01", categoria(ana, "Salário", "RECEITA"), forma(ana, "Pix"), "5000");
        put("/api/v1/configuracoes", ana, Map.of("limiteAtencao", 85, "anoInicial", 2030));
        var bruno = novaPessoa();
        var r = get(PAINEL + "?mes=2027-03", bruno);
        valores(r, "0.00", "0.00", "0.00", "0.00");
        assertThat(r.corpo().path("recentes").size()).isZero();
        assertThat(get(MESES, bruno).corpo().path("meses").size()).isEqualTo(36);
    }
}
