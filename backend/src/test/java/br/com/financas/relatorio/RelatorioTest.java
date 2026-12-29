package br.com.financas.relatorio;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeMetas;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;

/** REL-01 a REL-05, com RN15. Hoje é 10/03/2027. */
class RelatorioTest extends TesteDeMetas {

    private static final String RELATORIOS = "/api/v1/relatorios";

    private static String texto(JsonNode no, String campo) {
        return no.path(campo).isNull() ? null : no.path(campo).asString();
    }

    private static BigDecimal soma(JsonNode meses, String campo) {
        return meses.valueStream().map(m -> new BigDecimal(m.path(campo).asString()))
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
    }

    private record Cenario(Pessoa pessoa, long mercado, long moradia) {
    }

    private Cenario cenario() {
        Pessoa p = novaPessoa();
        long mercado = despesa(p, "Mercado", 1, "VARIAVEL");
        long moradia = despesa(p, "Moradia", 1, "FIXA");
        long salario = categoria(p, "Salário", "RECEITA");
        long guardei = categoria(p, "Guardei", "GUARDAR");
        long saquei = categoria(p, "Saquei", "RETIRAR");
        long pix = forma(p, "Pix");
        salvarPlano(p, plano("1000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "200", "1000", 6));

        lancar(p, "2026-11-05", guardei, pix, "300");
        lancar(p, "2027-01-05", salario, pix, "5000");
        lancar(p, "2027-01-06", guardei, pix, "500");
        lancar(p, "2027-01-07", saquei, pix, "100");
        lancar(p, "2027-02-10", mercado, pix, "333.33");
        lancar(p, "2027-03-01", salario, pix, "1000");
        lancar(p, "2027-03-02", saquei, pix, "500");
        lancar(p, "2027-12-31", mercado, pix, "0.10");
        lancar(p, "2028-01-01", salario, pix, "999");
        lancar(p, "2028-01-01", guardei, pix, "999");
        // fixo de outubro a dezembro: 3 meses de 100
        criar(FIXOS, p, fixo("Aluguel", moradia, pix, "100", 5, "2027-10", null));
        return new Cenario(p, mercado, moradia);
    }

    @Test
    void cadaMesEIgualAoPainelEOTotalEASomaDos12() {
        var c = cenario();
        var r = ok(RELATORIOS + "?ano=2027", c.pessoa());

        assertThat(r.path("ano").asInt()).isEqualTo(2027);
        var meses = r.path("meses");
        assertThat(meses.size()).isEqualTo(12);
        for (var mes : meses) {
            var painel = ok("/api/v1/painel?mes=" + mes.path("mes").asString(), c.pessoa());
            for (String campo : new String[] {"receitas", "despesas", "saldo", "reservaDoMes"}) {
                assertThat(texto(mes, campo)).as(mes.path("mes").asString() + " " + campo)
                        .isEqualTo(texto(painel, campo));
            }
        }
        var total = r.path("total");
        for (String campo : new String[] {"receitas", "despesas", "saldo", "reservaDoMes"}) {
            assertThat(new BigDecimal(total.path(campo).asString())).as(campo).isEqualByComparingTo(soma(meses, campo));
        }
        assertThat(texto(total, "receitas")).isEqualTo("6000.00");
        assertThat(texto(total, "despesas")).isEqualTo("633.43");
        assertThat(texto(total, "reservaDoMes")).isEqualTo("-100.00");
        assertThat(texto(total, "saldo")).isEqualTo("5466.57");
    }

    @Test
    void percentualPoupadoSegueRN15ESaldoDaReservaAcumulaDesdeAntes() {
        var c = cenario();
        var r = ok(RELATORIOS + "?ano=2027", c.pessoa());
        var meses = r.path("meses");

        // (500 − 100) ÷ 5.000
        assertThat(texto(meses.get(0), "percentualPoupado")).isEqualTo("8.0");
        assertThat(texto(meses.get(1), "percentualPoupado")).isNull();
        assertThat(texto(meses.get(2), "percentualPoupado")).isEqualTo("-50.0");
        // no ano: −100 ÷ 6.000, e não a média dos meses
        assertThat(texto(r.path("total"), "percentualPoupado")).isEqualTo("-1.7");

        // já guardado 1.000 + 300 de 2026 + 500 − 100
        assertThat(texto(meses.get(0), "saldoDaReserva")).isEqualTo("1700.00");
        assertThat(texto(meses.get(1), "saldoDaReserva")).isEqualTo("1700.00");
        assertThat(texto(meses.get(2), "saldoDaReserva")).isEqualTo("1200.00");
        assertThat(texto(meses.get(11), "saldoDaReserva")).isEqualTo("1200.00");
        assertThat(texto(r.path("total"), "saldoDaReserva")).isEqualTo("1200.00");
        assertThat(texto(ok(CONFERENCIA + "?mes=2027-01", c.pessoa()).path("reserva"), "guardado"))
                .isEqualTo("1700.00");
        assertThat(texto(ok(RELATORIOS + "?ano=2028", c.pessoa()).path("meses").get(0), "saldoDaReserva"))
                .isEqualTo("2199.00");

        assertThat(texto(meses.get(0), "barraReceitas")).isEqualTo("100.0");
        assertThat(texto(meses.get(2), "barraReceitas")).isEqualTo("20.0");
        assertThat(texto(meses.get(0), "barraReserva")).isEqualTo("100.0");
        assertThat(texto(meses.get(2), "barraReserva")).isEqualTo("70.6");
    }

    @Test
    void categoriasENaturezaSomamOs12Meses() {
        var c = cenario();
        var r = ok(RELATORIOS + "?ano=2027", c.pessoa());

        BigDecimal metaMercado = new BigDecimal("0.00");
        BigDecimal realizadoMercado = new BigDecimal("0.00");
        for (int mes = 1; mes <= 12; mes++) {
            var linha = da(ok(CONFERENCIA + "?mes=2027-%02d".formatted(mes), c.pessoa()), c.mercado());
            metaMercado = metaMercado.add(new BigDecimal(linha.path("meta").asString()));
            realizadoMercado = realizadoMercado.add(new BigDecimal(linha.path("realizado").asString()));
        }
        var mercado = da(r, c.mercado());
        assertThat(texto(mercado, "realizado")).isEqualTo("333.43").isEqualTo(realizadoMercado.toPlainString());
        assertThat(texto(mercado, "meta")).isEqualTo(metaMercado.toPlainString());
        assertThat(texto(mercado, "diferenca")).isEqualTo(metaMercado.subtract(realizadoMercado).toPlainString());
        var moradia = da(r, c.moradia());
        assertThat(texto(moradia, "realizado")).isEqualTo("300.00");

        var fixa = r.path("natureza").get(0);
        assertThat(texto(fixa, "natureza")).isEqualTo("FIXA");
        assertThat(texto(fixa, "meta")).isEqualTo(texto(moradia, "meta"));
        assertThat(texto(fixa, "realizado")).isEqualTo("300.00");
        assertThat(texto(fixa, "diferenca")).isEqualTo(texto(moradia, "diferenca"));
        assertThat(texto(r.path("natureza").get(1), "realizado")).isEqualTo("333.43");
    }

    @Test
    void semAnoUsaOAtualNoFusoDoApp() {
        var ana = novaPessoa();
        var r = ok(RELATORIOS, ana);
        assertThat(r.path("ano").asInt()).isEqualTo(2027);
        assertThat(r.path("categorias").size()).isZero();
        assertThat(texto(r.path("total"), "percentualPoupado")).isNull();
        assertThat(texto(r.path("meses").get(0), "barraReceitas")).isEqualTo("0.0");

        // 01:00 UTC de 1º de janeiro ainda é 31 de dezembro no Brasil
        relogio.fixar(Instant.parse("2028-01-01T01:00:00Z"));
        var token = post("/api/v1/auth/entrar", null, Map.of("email", ana.email(), "senha", SENHA))
                .corpo().path("token").asString();
        assertThat(ok(RELATORIOS, new Pessoa(ana.id(), ana.email(), token)).path("ano").asInt()).isEqualTo(2027);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "27", "1999", "2103", "2027-01"})
    void anoInvalidoDa400(String ano) {
        var r = get(RELATORIOS + "?ano=" + ano, novaPessoa());
        assertThat(r.status()).as(r.texto()).isEqualTo(400);
        assertThat(r.campo("ano")).isNotBlank();
    }

    @Test
    void semAutenticacaoDa401EOutroUsuarioNaoVeNada() {
        cenario();
        assertThat(get(RELATORIOS, null).status()).isEqualTo(401);

        var bruno = novaPessoa();
        var r = ok(RELATORIOS + "?ano=2027", bruno);
        for (String campo : new String[] {"receitas", "despesas", "saldo", "reservaDoMes", "saldoDaReserva"}) {
            assertThat(texto(r.path("total"), campo)).as(campo).isEqualTo("0.00");
        }
        assertThat(r.path("categorias").size()).isZero();
    }
}
