package br.com.financas.lancamento;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteComLancamentos;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.JsonNode;

/** RN02 pela API: LAN-04, LAN-05 por cartão e CAD-04. */
class FaturaTest extends TesteComLancamentos {

    private long cartao(Pessoa p, String nome, int fechamento, int vencimento) {
        var r = post(FORMAS, p, Map.of("nome", nome, "cartao", true,
                "diaFechamento", fechamento, "diaVencimento", vencimento));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }

    private JsonNode painel(Pessoa p, String mes) {
        var r = get("/api/v1/painel?mes=" + mes, p);
        assertThat(r.status()).as(r.texto()).isEqualTo(200);
        return r.corpo();
    }

    private List<Long> idsDoMes(Pessoa p, String mes) {
        var r = get(LANCAMENTOS + "?mes=" + mes, p);
        assertThat(r.status()).as(r.texto()).isEqualTo(200);
        return lista(r.corpo().path("lancamentos")).stream().map(l -> l.path("id").asLong()).toList();
    }

    private static List<JsonNode> lista(JsonNode no) {
        return StreamSupport.stream(no.spliterator(), false).toList();
    }

    private JsonNode fatura(Pessoa p, String mes, long cartao) {
        return lista(painel(p, mes).path("faturas")).stream()
                .filter(f -> f.path("formaPagamentoId").asLong() == cartao)
                .findFirst().orElse(null);
    }

    @ParameterizedTest(name = "fecha {0}, vence {1}, compra {2}: conta em {4}")
    @CsvSource({
        " 5, 12, 2027-03-04, 2027-03-12, 2027-03",
        " 5, 12, 2027-03-05, 2027-04-12, 2027-04",
        "28,  5, 2027-03-27, 2027-04-05, 2027-04",
        "28,  5, 2027-03-28, 2027-05-05, 2027-05",
        "10, 10, 2027-03-09, 2027-04-10, 2027-04",
        "31, 10, 2027-02-28, 2027-04-10, 2027-04",
        "28,  5, 2026-12-28, 2027-02-05, 2027-02",
        " 5, 12, 2026-12-05, 2027-01-12, 2027-01",
    })
    void cadaCasoContaNoMesDoVencimento(int fechamento, int vencimento, String compra, String venceEm, String contaEm) {
        var ana = novaPessoa();
        long mercado = categoria(ana, "Mercado", "DESPESA");
        long azul = cartao(ana, "Azul", fechamento, vencimento);

        var criado = post(LANCAMENTOS, ana, dados(compra, mercado, azul, "100.10"));

        assertThat(criado.status()).as(criado.texto()).isEqualTo(201);
        assertThat(criado.corpo().path("data").asString()).isEqualTo(compra);
        assertThat(criado.corpo().path("faturaVenceEm").asString()).isEqualTo(venceEm);
        assertThat(criado.corpo().path("contaEm").asString()).isEqualTo(contaEm);
        long id = criado.corpo().path("id").asLong();
        assertThat(idsDoMes(ana, contaEm)).containsExactly(id);
        assertThat(painel(ana, contaEm).path("despesas").asString()).isEqualTo("100.10");
        assertThat(fatura(ana, contaEm, azul).path("total").asString()).isEqualTo("100.10");
        assertThat(fatura(ana, contaEm, azul).path("venceEm").asString()).isEqualTo(venceEm);
        // em nenhum outro mês por perto ele aparece
        var mes = java.time.YearMonth.parse(contaEm);
        for (int d = -3; d <= 3; d++) {
            if (d != 0) {
                assertThat(idsDoMes(ana, mes.plusMonths(d).toString())).isEmpty();
            }
        }
    }

    @Test
    void foraDoCartaoContaNoMesDaData() {
        var ana = novaPessoa();
        long id = post(LANCAMENTOS, ana, dados("2027-03-31", categoria(ana, "Mercado", "DESPESA"),
                forma(ana, "Pix"), "1.00")).corpo().path("id").asLong();
        var lido = get(LANCAMENTOS + "/" + id, ana).corpo();
        assertThat(lido.path("contaEm").asString()).isEqualTo("2027-03");
        assertThat(lido.path("faturaVenceEm").isNull()).isTrue();
        assertThat(idsDoMes(ana, "2027-03")).containsExactly(id);
        assertThat(painel(ana, "2027-03").path("faturas").size()).isZero();
    }

    @Test
    void totalDaFaturaPorCartaoSomaSoAsDespesasDoMes() {
        var ana = novaPessoa();
        long mercado = categoria(ana, "Mercado", "DESPESA");
        long estorno = categoria(ana, "Estorno", "RECEITA");
        long azul = cartao(ana, "Azul", 5, 12);
        long roxo = cartao(ana, "Roxo", 28, 5);
        long vazio = cartao(ana, "Vazio", 1, 31);
        long pix = forma(ana, "Pix");
        lancar(ana, "2027-03-05", mercado, azul, "0.10"); // vence 12/04
        lancar(ana, "2027-04-04", mercado, azul, "0.20"); // vence 12/04
        lancar(ana, "2027-04-05", mercado, azul, "999.00"); // vence 12/05
        lancar(ana, "2027-02-28", mercado, roxo, "50.00"); // fecha 28: vence 05/04
        lancar(ana, "2027-04-10", estorno, azul, "7.00"); // vence 12/05
        lancar(ana, "2027-03-10", estorno, azul, "5.00"); // vence 12/04
        lancar(ana, "2027-04-10", mercado, pix, "3.00");

        var abril = painel(ana, "2027-04");

        assertThat(abril.path("faturas").size()).isEqualTo(3);
        assertThat(fatura(ana, "2027-04", azul).path("total").asString()).isEqualTo("0.30");
        assertThat(fatura(ana, "2027-04", azul).path("cartao").asString()).isEqualTo("Azul");
        assertThat(fatura(ana, "2027-04", roxo).path("total").asString()).isEqualTo("50.00");
        assertThat(fatura(ana, "2027-04", vazio).path("total").asString()).isEqualTo("0.00");
        assertThat(fatura(ana, "2027-04", vazio).path("venceEm").asString()).isEqualTo("2027-04-30");
        assertThat(abril.path("despesas").asString()).isEqualTo("53.30");
        assertThat(abril.path("receitas").asString()).isEqualTo("5.00");

        // LAN-05: os totais por forma ou cartão seguem o mesmo mês
        var porForma = lista(get(LANCAMENTOS + "?mes=2027-04", ana).corpo().path("porFormaPagamento"));
        assertThat(porForma).extracting(t -> t.path("nome").asString()).containsExactly("Azul", "Pix", "Roxo");
        assertThat(porForma).extracting(t -> t.path("cartao").asBoolean()).containsExactly(true, false, true);
        assertThat(porForma.getFirst().path("despesas").asString()).isEqualTo("0.30");

        // desativado sem compra no mês some; com compra continua
        patch(FORMAS + "/" + vazio + "/situacao", ana, Map.of("ativa", false));
        patch(FORMAS + "/" + azul + "/situacao", ana, Map.of("ativa", false));
        assertThat(fatura(ana, "2027-04", vazio)).isNull();
        assertThat(fatura(ana, "2027-04", azul).path("total").asString()).isEqualTo("0.30");
    }

    @Test
    void mudarOsDiasOuOTipoDaFormaRecalcula() {
        var ana = novaPessoa();
        long mercado = categoria(ana, "Mercado", "DESPESA");
        long azul = cartao(ana, "Azul", 5, 12);
        long id = lancar(ana, "2027-03-10", mercado, azul, "10.00");
        assertThat(idsDoMes(ana, "2027-04")).containsExactly(id);

        put(FORMAS + "/" + azul, ana,
                Map.of("nome", "Azul", "cartao", true, "diaFechamento", 15, "diaVencimento", 20));
        assertThat(idsDoMes(ana, "2027-04")).isEmpty();
        assertThat(idsDoMes(ana, "2027-03")).containsExactly(id);

        put(FORMAS + "/" + azul, ana,
                Map.of("nome", "Azul", "cartao", true, "diaFechamento", 11, "diaVencimento", 11));
        assertThat(idsDoMes(ana, "2027-05")).isEmpty();
        assertThat(idsDoMes(ana, "2027-04")).containsExactly(id);

        put(FORMAS + "/" + azul, ana, Map.of("nome", "Azul", "cartao", false));
        assertThat(idsDoMes(ana, "2027-03")).containsExactly(id);
    }

    @Test
    void osLimitesDeDataNaoQuebram() {
        var ana = novaPessoa();
        long mercado = categoria(ana, "Mercado", "DESPESA");
        long azul = cartao(ana, "Azul", 28, 5);
        var ultimo = post(LANCAMENTOS, ana, dados("2102-12-31", mercado, azul, "1.00"));
        assertThat(ultimo.status()).as(ultimo.texto()).isEqualTo(201);
        assertThat(ultimo.corpo().path("contaEm").asString()).isEqualTo("2103-02");
        assertThat(idsDoMes(ana, "2102-12")).isEmpty();
        assertThat(painel(ana, "2102-12").path("faturas").size()).isEqualTo(1);
        lancar(ana, "2000-01-01", mercado, azul, "1.00"); // vence 05/02/2000
        assertThat(idsDoMes(ana, "2000-01")).isEmpty();
        assertThat(idsDoMes(ana, "2000-02")).hasSize(1);
    }

    @Test
    void cartaoUsadoNaoEExcluido() {
        var ana = novaPessoa();
        long azul = cartao(ana, "Azul", 5, 12);
        lancar(ana, "2027-03-10", categoria(ana, "Mercado", "DESPESA"), azul, "1.00");
        var r = delete(FORMAS + "/" + azul, ana);
        assertThat(r.status()).isEqualTo(409);
        assertThat(r.mensagem()).contains("Desative");
    }

    @Test
    void outroUsuarioNaoVeNemUsaOCartaoEOsDadosExigemEntrada() {
        var ana = novaPessoa();
        var bruno = novaPessoa();
        long azul = cartao(ana, "Azul", 5, 12);
        lancar(ana, "2027-03-10", categoria(ana, "Mercado", "DESPESA"), azul, "10.00");

        assertThat(painel(bruno, "2027-04").path("faturas").size()).isZero();
        assertThat(idsDoMes(bruno, "2027-04")).isEmpty();
        var r = post(LANCAMENTOS, bruno, dados("2027-03-10", categoria(bruno, "Mercado", "DESPESA"), azul, "1.00"));
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("formaPagamentoId")).isNotEmpty();
        assertThat(get("/api/v1/painel?mes=2027-04", null).status()).isEqualTo(401);
        assertThat(get(LANCAMENTOS + "?mes=2027-04", null).status()).isEqualTo(401);
    }
}
