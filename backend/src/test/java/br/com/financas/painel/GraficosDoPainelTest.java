package br.com.financas.painel;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeMetas;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** VIS-03 a VIS-07. Hoje é 10/03/2027. */
class GraficosDoPainelTest extends TesteDeMetas {

    private static String texto(JsonNode no, String campo) {
        return no.path(campo).isNull() ? null : no.path(campo).asString();
    }

    @Test
    void variacaoContraOMesAnteriorInclusiveQuedaEViradaDoAno() {
        var ana = novaPessoa();
        long salario = categoria(ana, "Salário", "RECEITA");
        long mercado = categoria(ana, "Mercado", "DESPESA");
        long pix = forma(ana, "Pix");
        lancar(ana, "2026-12-10", salario, pix, "3000");
        lancar(ana, "2027-01-10", salario, pix, "2000");
        lancar(ana, "2027-01-11", mercado, pix, "150");
        lancar(ana, "2027-02-11", mercado, pix, "200");

        var janeiro = ok(PAINEL + "?mes=2027-01", ana).path("variacao");
        assertThat(texto(janeiro, "mesAnterior")).isEqualTo("2026-12");
        assertThat(texto(janeiro.path("receitas"), "valor")).isEqualTo("-1000.00");
        assertThat(texto(janeiro.path("receitas"), "percentual")).isEqualTo("-33.3");
        assertThat(texto(janeiro.path("despesas"), "valor")).isEqualTo("150.00");
        assertThat(texto(janeiro.path("despesas"), "percentual")).isNull();

        var fevereiro = ok(PAINEL + "?mes=2027-02", ana).path("variacao");
        assertThat(texto(fevereiro.path("despesas"), "percentual")).isEqualTo("33.3");
        assertThat(texto(fevereiro.path("receitas"), "percentual")).isEqualTo("-100.0");
    }

    @Test
    void historicoTemOs12MesesAteOEscolhidoComOsValoresDoPainel() {
        var ana = novaPessoa();
        long salario = categoria(ana, "Salário", "RECEITA");
        long mercado = categoria(ana, "Mercado", "DESPESA");
        long pix = forma(ana, "Pix");
        lancar(ana, "2026-03-31", salario, pix, "9999");
        lancar(ana, "2026-04-01", salario, pix, "400");
        lancar(ana, "2027-03-10", mercado, pix, "100");

        var historico = ok(PAINEL + "?mes=2027-03", ana).path("historico");

        assertThat(historico.size()).isEqualTo(12);
        assertThat(texto(historico.get(0), "mes")).isEqualTo("2026-04");
        assertThat(texto(historico.get(11), "mes")).isEqualTo("2027-03");
        assertThat(texto(historico.get(0), "receitas")).isEqualTo("400.00");
        assertThat(texto(historico.get(0), "barraReceitas")).isEqualTo("100.0");
        assertThat(texto(historico.get(11), "despesas")).isEqualTo("100.00");
        assertThat(texto(historico.get(11), "barraDespesas")).isEqualTo("25.0");
        for (var mes : historico) {
            var painel = ok(PAINEL + "?mes=" + texto(mes, "mes"), ana);
            assertThat(texto(mes, "receitas")).isEqualTo(texto(painel, "receitas"));
            assertThat(texto(mes, "despesas")).isEqualTo(texto(painel, "despesas"));
        }
    }

    @Test
    void despesasPorCategoriaSomamOTotalEIndicadoresSaoOsDaConferencia() {
        var ana = novaPessoa();
        long mercado = despesa(ana, "Mercado", 1, "VARIAVEL");
        long moradia = despesa(ana, "Moradia", 1, "FIXA");
        long pix = forma(ana, "Pix");
        salvarPlano(ana, plano("2000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "200", "450", 6));
        lancar(ana, "2027-02-05", mercado, pix, "300");
        lancar(ana, "2027-03-05", mercado, pix, "100");
        criar(FIXOS, ana, fixo("Aluguel", moradia, pix, "950", 5, "2027-03", null));

        var painel = ok(PAINEL + "?mes=2027-03", ana);
        var conferencia = ok(CONFERENCIA + "?mes=2027-03", ana);

        var despesas = painel.path("despesasPorCategoria");
        assertThat(despesas.size()).isEqualTo(2);
        assertThat(texto(despesas.get(0), "categoria")).isEqualTo("Moradia");
        assertThat(texto(despesas.get(0), "percentual")).isEqualTo("90.5");
        assertThat(texto(despesas.get(0), "barra")).isEqualTo("100.0");
        assertThat(despesas.valueStream().map(d -> new BigDecimal(texto(d, "total")))
                .reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo(texto(painel, "despesas"));

        var indicadores = painel.path("indicadores");
        var gastos = indicadores.path("metaDeGastos");
        assertThat(texto(gastos, "meta")).isEqualTo("1800.00");
        assertThat(texto(gastos, "realizado")).isEqualTo("1050.00");
        assertThat(texto(gastos, "percentual")).isEqualTo("58.3");
        assertThat(texto(gastos, "estado")).isEqualTo("DENTRO");
        var reserva = indicadores.path("reserva");
        for (String campo : new String[] {"media", "meta", "guardado", "falta", "cobertura", "previsao"}) {
            assertThat(texto(reserva, campo)).as(campo).isEqualTo(texto(conferencia.path("reserva"), campo));
        }
        assertThat(texto(reserva, "percentual")).isEqualTo("25.0");
        for (long categoria : new long[] {mercado, moradia}) {
            var daqui = indicadores.path("categorias").valueStream()
                    .filter(c -> c.path("categoriaId").asLong() == categoria).findFirst().orElseThrow();
            for (String campo : new String[] {"meta", "realizado", "percentual", "estado", "media"}) {
                assertThat(texto(daqui, campo)).as(campo).isEqualTo(texto(da(conferencia, categoria), campo));
            }
        }
        for (int i = 0; i < 2; i++) {
            for (String campo : new String[] {"natureza", "meta", "realizado", "diferenca"}) {
                assertThat(texto(painel.path("natureza").get(i), campo))
                        .isEqualTo(texto(conferencia.path("natureza").get(i), campo));
            }
        }
        // a moradia passou da meta de 900: a barra para no cheio
        assertThat(texto(indicadores.path("categorias").get(1), "estado")).isEqualTo("ESTOUROU");
        assertThat(texto(indicadores.path("categorias").get(1), "barra")).isEqualTo("100.0");
    }

    @Test
    void semNadaNaoDaErroEOutroUsuarioNaoVeNada() {
        var ana = novaPessoa();
        lancar(ana, "2027-03-05", categoria(ana, "Mercado", "DESPESA"), forma(ana, "Pix"), "100");

        var r = ok(PAINEL, novaPessoa());

        assertThat(r.path("primeiroUso").asBoolean()).isTrue();
        assertThat(r.path("despesasPorCategoria").size()).isZero();
        assertThat(r.path("historico").valueStream().map(m -> texto(m, "despesas"))).containsOnly("0.00");
        assertThat(texto(r.path("indicadores").path("metaDeGastos"), "estado")).isEqualTo("SEM_META");
        assertThat(texto(r.path("indicadores").path("metaDeGastos"), "percentual")).isNull();
        assertThat(texto(r.path("indicadores").path("reserva"), "meta")).isNull();
        assertThat(texto(r.path("indicadores").path("reserva"), "percentual")).isNull();
        assertThat(ok(PAINEL, ana).path("primeiroUso").asBoolean()).isFalse();
        assertThat(get(PAINEL, null).status()).isEqualTo(401);
    }

    /** VIS-17: a rosca vem pronta do servidor. As fatias fecham os 100 mesmo quando o arredondamento sobra. */
    @Test
    void fatiasDaRoscaComecamOndeAAnteriorTerminaEFechamCem() {
        var ana = novaPessoa();
        long pix = forma(ana, "Pix");
        for (String nome : new String[] {"Água", "Luz", "Gás"}) {
            lancar(ana, "2027-03-05", categoria(ana, nome, "DESPESA"), pix, "100");
        }

        var despesas = ok(PAINEL + "?mes=2027-03", ana).path("despesasPorCategoria");

        assertThat(despesas.valueStream().map(d -> texto(d, "inicio"))).containsExactly("0.0", "33.3", "66.7");
        assertThat(despesas.valueStream().map(d -> texto(d, "fatia"))).containsExactly("33.3", "33.4", "33.3");
    }

    @Test
    void roscaDeUmaCategoriaSoEDeValoresEnormes() {
        var ana = novaPessoa();
        long pix = forma(ana, "Pix");
        long grande = categoria(ana, "Grande", "DESPESA");
        lancar(ana, "2027-03-05", grande, pix, "9999999999999.99");

        var uma = ok(PAINEL + "?mes=2027-03", ana).path("despesasPorCategoria").get(0);
        assertThat(texto(uma, "inicio")).isEqualTo("0.0");
        assertThat(texto(uma, "fatia")).isEqualTo("100.0");

        lancar(ana, "2027-03-05", categoria(ana, "Miúda", "DESPESA"), pix, "0.01");
        var duas = ok(PAINEL + "?mes=2027-03", ana).path("despesasPorCategoria");
        assertThat(texto(duas.get(1), "inicio")).isEqualTo("100.0");
        assertThat(texto(duas.get(1), "fatia")).isEqualTo("0.0");
    }

    /** Um mês com 7 categorias com gasto e 3 sem, todas com meta de 450. */
    private Pessoa mesComSeteGastos() {
        var ana = novaPessoa();
        long pix = forma(ana, "Pix");
        String[][] gastos = {{"Água", null}, {"Alimentação", "440"}, {"Educação", null}, {"Internet e telefone", "110"},
                {"Lazer", "700"}, {"Luz", null}, {"Moradia", "1190"}, {"Outros", "50"}, {"Saúde", "80"},
                {"Transporte", "90"}};
        for (String[] gasto : gastos) {
            long categoria = categoria(ana, gasto[0], "DESPESA");
            put(METAS, ana, meta(categoria, "2027-03", "450"));
            if (gasto[1] != null) {
                lancar(ana, "2027-03-05", categoria, pix, gasto[1]);
            }
        }
        return ana;
    }

    /** VIS-06 e VIS-17: a amostra das metas começa pelas estouradas, depois atenção, depois o maior uso. */
    @Test
    void metasEmDestaqueVemDaMaisUrgenteParaAMenos() {
        var indicadores = ok(PAINEL + "?mes=2027-03", mesComSeteGastos()).path("indicadores");

        assertThat(indicadores.path("emDestaque").valueStream().map(c -> texto(c, "categoria")))
                .containsExactly("Moradia", "Lazer", "Alimentação", "Internet e telefone", "Transporte", "Saúde",
                        "Outros", "Água", "Educação", "Luz");
        // o detalhe continua em ordem de nome
        assertThat(indicadores.path("categorias").valueStream().map(c -> texto(c, "categoria")))
                .startsWith("Água", "Alimentação", "Educação");
    }

    @Test
    void metasEmDestaqueDeixamDeForaAsSemMetaESemGasto() {
        var ana = novaPessoa();
        despesa(ana, "Parada", 0, "VARIAVEL");
        long zerada = despesa(ana, "Zerada com gasto", 0, "VARIAVEL");
        lancar(ana, "2027-03-05", zerada, forma(ana, "Pix"), "1");

        var destaque = ok(PAINEL + "?mes=2027-03", ana).path("indicadores").path("emDestaque");

        assertThat(destaque.valueStream().map(c -> texto(c, "categoria"))).containsExactly("Zerada com gasto");
    }

    /** VIS-17: o que passa das 3 maiores vai somado numa linha só. */
    @Test
    void demaisDespesasSomamOQuePassaDasTresMaiores() {
        var painel = ok(PAINEL + "?mes=2027-03", mesComSeteGastos());

        var demais = painel.path("demaisDespesas");
        assertThat(demais.path("quantidade").asInt()).isEqualTo(4);
        assertThat(texto(demais, "total")).isEqualTo("330.00");
        assertThat(texto(demais, "percentual")).isEqualTo("12.4");
    }

    @Test
    void comAteTresCategoriasNaoHaDemaisDespesas() {
        var ana = novaPessoa();
        long pix = forma(ana, "Pix");
        for (String nome : new String[] {"A", "B", "C"}) {
            lancar(ana, "2027-03-05", categoria(ana, nome, "DESPESA"), pix, "10");
        }

        assertThat(ok(PAINEL + "?mes=2027-03", ana).path("demaisDespesas").isNull()).isTrue();
        assertThat(ok(PAINEL + "?mes=2027-03", novaPessoa()).path("demaisDespesas").isNull()).isTrue();
    }
}
