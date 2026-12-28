package br.com.financas.lancamento;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteComLancamentos;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;

/** LAN-01, LAN-02 (RN01), LAN-03, LAN-05, RT03 e CAD-08. */
class LancamentoTest extends TesteComLancamentos {

    private record Base(Pessoa pessoa, long mercado, long salario, long pix) {
    }

    private Base base() {
        Pessoa p = novaPessoa();
        return new Base(p, categoria(p, "Mercado", "DESPESA"), categoria(p, "Salário", "RECEITA"), forma(p, "Pix"));
    }

    private int quantidade(Pessoa p, String mes) {
        return get(LANCAMENTOS + "?mes=" + mes, p).corpo().path("lancamentos").size();
    }

    @Test
    void criaListaConsultaEditaEExclui() {
        var b = base();
        var corpo = dados("2027-03-05", b.mercado(), b.pix(), "1234.56");
        corpo.put("descricao", "  Feira   do  mês ");
        corpo.put("observacao", "linha 1\r\nlinha 2");
        var criado = post(LANCAMENTOS, b.pessoa(), corpo);
        assertThat(criado.status()).as(criado.texto()).isEqualTo(201);
        long id = criado.corpo().path("id").asLong();

        var lido = get(LANCAMENTOS + "/" + id, b.pessoa()).corpo();
        assertThat(lido.path("data").asString()).isEqualTo("2027-03-05");
        assertThat(lido.path("descricao").asString()).isEqualTo("Feira do mês");
        assertThat(lido.path("categoria").asString()).isEqualTo("Mercado");
        assertThat(lido.path("formaPagamento").asString()).isEqualTo("Pix");
        assertThat(lido.path("tipo").asString()).isEqualTo("DESPESA");
        assertThat(lido.path("valor").asString()).isEqualTo("1234.56");
        assertThat(lido.path("observacao").asString()).isEqualTo("linha 1\nlinha 2");
        assertThat(lido.has("usuarioId")).isFalse();
        assertThat(get(LANCAMENTOS + "?mes=2027-03", b.pessoa()).corpo().path("lancamentos").get(0)
                .path("id").asLong()).isEqualTo(id);

        long boleto = forma(b.pessoa(), "Boleto");
        var novo = dados("2027-04-01", b.salario(), boleto, "50");
        novo.put("descricao", "Outro");
        var editado = put(LANCAMENTOS + "/" + id, b.pessoa(), novo);
        assertThat(editado.status()).as(editado.texto()).isEqualTo(200);
        assertThat(editado.corpo().path("tipo").asString()).isEqualTo("RECEITA");
        assertThat(editado.corpo().path("valor").asString()).isEqualTo("50.00");
        assertThat(editado.corpo().path("formaPagamento").asString()).isEqualTo("Boleto");
        assertThat(editado.corpo().path("observacao").isNull()).isTrue();
        assertThat(quantidade(b.pessoa(), "2027-03")).isZero();
        assertThat(quantidade(b.pessoa(), "2027-04")).isEqualTo(1);

        assertThat(delete(LANCAMENTOS + "/" + id, b.pessoa()).status()).isEqualTo(204);
        assertThat(quantidade(b.pessoa(), "2027-04")).isZero();
        assertThat(delete(LANCAMENTOS + "/" + id, b.pessoa()).status()).isEqualTo(404);
    }

    @ParameterizedTest
    @CsvSource({"2026-12-31,2026-12,2027-01", "2027-01-01,2027-01,2026-12", "2027-02-28,2027-02,2027-03",
        "2028-02-29,2028-02,2028-03", "2027-03-31,2027-03,2027-04"})
    void cadaDataContaSoNoSeuMes(String data, String mes, String vizinho) {
        var b = base();
        lancar(b.pessoa(), data, b.mercado(), b.pix(), "1.00");
        assertThat(quantidade(b.pessoa(), mes)).isEqualTo(1);
        assertThat(quantidade(b.pessoa(), vizinho)).isZero();
        assertThat(jdbc.queryForObject("SELECT CAST(data AS CHAR) FROM lancamento WHERE usuario_id = ?",
                String.class, b.pessoa().id())).isEqualTo(data);
    }

    /** RN01: o tipo enviado pelo cliente não vale. */
    @Test
    void tipoEnviadoNoCorpoEIgnorado() {
        var b = base();
        var corpo = dados("2027-03-05", b.mercado(), b.pix(), "10.00");
        corpo.put("tipo", "RECEITA");
        var r = post(LANCAMENTOS, b.pessoa(), corpo);
        assertThat(r.status()).isEqualTo(201);
        assertThat(r.corpo().path("tipo").asString()).isEqualTo("DESPESA");
    }

    @Test
    void camposObrigatorios() {
        var b = base();
        var r = post(LANCAMENTOS, b.pessoa(), "{}");
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("data")).isEqualTo("Informe a data.");
        assertThat(r.campo("descricao")).isEqualTo("Informe a descrição.");
        assertThat(r.campo("categoriaId")).isEqualTo("Escolha a categoria.");
        assertThat(r.campo("formaPagamentoId")).isEqualTo("Escolha a forma de pagamento.");
        assertThat(r.campo("valor")).isEqualTo("Informe o valor.");
        assertThat(post(LANCAMENTOS, b.pessoa(), "{ quebrado").status()).isEqualTo(400);
        assertThat(chamar(HttpMethod.POST, LANCAMENTOS, b.pessoa().token(), null).status()).isEqualTo(400);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "\"0\"", "-1", "\"-0.01\"", "10.005", "\"10.005\"", "1.000",
        "10000000000000", "\"10000000000000.00\"", "1e20", "1e2", "\"abc\"", "\"1,50\"", "\"\"", "\" 1\"",
        "true", "[1]", "{}", "null", "1.00000000000000000001"})
    void valorInvalidoDa400ENadaEGravado(String valor) {
        var b = base();
        var r = post(LANCAMENTOS, b.pessoa(), "{\"data\":\"2027-03-05\",\"descricao\":\"x\",\"categoriaId\":"
                + b.mercado() + ",\"formaPagamentoId\":" + b.pix() + ",\"valor\":" + valor + "}");
        assertThat(r.status()).as(r.texto()).isEqualTo(400);
        assertThat(r.campo("valor")).isNotBlank();
        assertThat(quantidade(b.pessoa(), "2027-03")).isZero();
    }

    @ParameterizedTest
    @CsvSource({"0.01,0.01", "9999999999999.99,9999999999999.99", "\"9999999999999.99\",9999999999999.99",
        "10,10.00", "0.1,0.10", "\"007.50\",7.50"})
    void valorAceitoVoltaExato(String enviado, String devolvido) {
        var b = base();
        var r = post(LANCAMENTOS, b.pessoa(), "{\"data\":\"2027-03-05\",\"descricao\":\"x\",\"categoriaId\":"
                + b.mercado() + ",\"formaPagamentoId\":" + b.pix() + ",\"valor\":" + enviado + "}");
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        assertThat(r.corpo().path("valor").asString()).isEqualTo(devolvido);
        assertThat(get(LANCAMENTOS + "/" + r.corpo().path("id").asLong(), b.pessoa()).corpo().path("valor")
                .asString()).isEqualTo(devolvido);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2027-02-30", "2027-02-29", "2027-13-01", "amanhã", "0001-01-01", "1999-12-31",
        "2103-01-01", "+99999-01-01", "2027-3-5", "2027-03-05T10:00:00"})
    void dataInvalidaDa400(String data) {
        var b = base();
        var r = post(LANCAMENTOS, b.pessoa(), dados(data, b.mercado(), b.pix(), "1.00"));
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("data")).isNotBlank();
    }

    @Test
    void textosLongosOuVazios() {
        var b = base();
        var corpo = dados("2027-03-05", b.mercado(), b.pix(), "1.00");
        corpo.put("descricao", "   ");
        assertThat(post(LANCAMENTOS, b.pessoa(), corpo).campo("descricao")).isEqualTo("Informe a descrição.");
        corpo.put("descricao", "x".repeat(101));
        assertThat(post(LANCAMENTOS, b.pessoa(), corpo).campo("descricao")).contains("100");
        corpo.put("descricao", "x");
        corpo.put("observacao", "y".repeat(501));
        assertThat(post(LANCAMENTOS, b.pessoa(), corpo).campo("observacao")).contains("500");
        // no limite, com emoji e metade solta de emoji, grava sem erro 500
        corpo.put("descricao", "😀".repeat(50));
        corpo.put("observacao", "a\u0000b# " + "é".repeat(490));
        // a metade solta vai como escape do JSON, para chegar inteira ao servidor
        var r = post(LANCAMENTOS, b.pessoa(), json.writeValueAsString(corpo).replace("#", "\\ud800"));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        assertThat(r.corpo().path("observacao").asString()).startsWith("ab ");
    }

    @Test
    void categoriaOuFormaInexistenteDa400() {
        var b = base();
        assertThat(post(LANCAMENTOS, b.pessoa(), dados("2027-03-05", 999_999, b.pix(), "1.00"))
                .campo("categoriaId")).isNotBlank();
        var r = post(LANCAMENTOS, b.pessoa(), dados("2027-03-05", b.mercado(), 999_999, "1.00"));
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("formaPagamentoId")).isNotBlank();
    }

    @Test
    void desativadaNaoAceitaLancamentoNovoMasOAntigoContinuaEditavel() {
        var b = base();
        long id = lancar(b.pessoa(), "2027-03-05", b.mercado(), b.pix(), "1.00");
        long outraCategoria = categoria(b.pessoa(), "Lazer", "DESPESA");
        long outraForma = forma(b.pessoa(), "Boleto");
        long outro = lancar(b.pessoa(), "2027-03-06", outraCategoria, outraForma, "2.00");
        patch(CATEGORIAS + "/" + b.mercado() + "/situacao", b.pessoa(), Map.of("ativa", false));
        patch(FORMAS + "/" + b.pix() + "/situacao", b.pessoa(), Map.of("ativa", false));

        assertThat(post(LANCAMENTOS, b.pessoa(), dados("2027-03-05", b.mercado(), outraForma, "1.00"))
                .campo("categoriaId")).contains("desativada");
        assertThat(post(LANCAMENTOS, b.pessoa(), dados("2027-03-05", outraCategoria, b.pix(), "1.00"))
                .campo("formaPagamentoId")).contains("desativada");
        // trocar outro lançamento para as desativadas também não pode
        assertThat(put(LANCAMENTOS + "/" + outro, b.pessoa(),
                dados("2027-03-06", b.mercado(), b.pix(), "2.00")).status()).isEqualTo(400);
        var r = put(LANCAMENTOS + "/" + id, b.pessoa(), dados("2027-03-07", b.mercado(), b.pix(), "9.00"));
        assertThat(r.status()).as(r.texto()).isEqualTo(200);
    }

    @Test
    void semAutenticacaoDa401() {
        var b = base();
        long id = lancar(b.pessoa(), "2027-03-05", b.mercado(), b.pix(), "1.00");
        String corpo = json.writeValueAsString(dados("2027-03-05", b.mercado(), b.pix(), "1.00"));
        for (var r : List.of(get(LANCAMENTOS, null), get(LANCAMENTOS + "/" + id, null),
                chamar(HttpMethod.POST, LANCAMENTOS, null, corpo),
                chamar(HttpMethod.PUT, LANCAMENTOS + "/" + id, null, corpo),
                delete(LANCAMENTOS + "/" + id, null))) {
            assertThat(r.status()).isEqualTo(401);
        }
    }

    @Test
    void outroUsuarioNaoVeNemUsaNada() {
        var ana = base();
        var bruno = base();
        long daAna = lancar(ana.pessoa(), "2027-03-05", ana.mercado(), ana.pix(), "1.00");
        long doBruno = lancar(bruno.pessoa(), "2027-03-05", bruno.mercado(), bruno.pix(), "2.00");

        assertThat(quantidade(bruno.pessoa(), "2027-03")).isEqualTo(1);
        assertThat(get(LANCAMENTOS + "/" + daAna, bruno.pessoa()).status()).isEqualTo(404);
        assertThat(put(LANCAMENTOS + "/" + daAna, bruno.pessoa(),
                dados("2027-03-05", bruno.mercado(), bruno.pix(), "9.00")).status()).isEqualTo(404);
        assertThat(delete(LANCAMENTOS + "/" + daAna, bruno.pessoa()).status()).isEqualTo(404);

        for (var corpo : List.of(dados("2027-03-05", ana.mercado(), bruno.pix(), "1.00"),
                dados("2027-03-05", bruno.mercado(), ana.pix(), "1.00"))) {
            assertThat(post(LANCAMENTOS, bruno.pessoa(), corpo).status()).isEqualTo(400);
            assertThat(put(LANCAMENTOS + "/" + doBruno, bruno.pessoa(), corpo).status()).isEqualTo(400);
        }
        // id e dono no corpo são ignorados
        var corpo = dados("2027-03-05", bruno.mercado(), bruno.pix(), "3.00");
        corpo.put("id", daAna);
        corpo.put("usuarioId", ana.pessoa().id());
        assertThat(post(LANCAMENTOS, bruno.pessoa(), corpo).corpo().path("id").asLong()).isNotEqualTo(daAna);

        assertThat(quantidade(ana.pessoa(), "2027-03")).isEqualTo(1);
        assertThat(quantidade(bruno.pessoa(), "2027-03")).isEqualTo(2);
        assertThat(get(LANCAMENTOS + "/" + daAna, ana.pessoa()).corpo().path("valor").asString()).isEqualTo("1.00");
        assertThat(get(LANCAMENTOS + "/" + doBruno, bruno.pessoa()).corpo().path("valor").asString())
                .isEqualTo("2.00");
    }

    @Test
    void totaisPorCategoriaEPorFormaSoDoMes() {
        var b = base();
        long lazer = categoria(b.pessoa(), "Lazer", "DESPESA");
        long boleto = forma(b.pessoa(), "Boleto");
        lancar(b.pessoa(), "2027-03-01", b.mercado(), b.pix(), "0.10");
        lancar(b.pessoa(), "2027-03-31", b.mercado(), boleto, "0.20");
        lancar(b.pessoa(), "2027-03-15", lazer, b.pix(), "7.00");
        lancar(b.pessoa(), "2027-03-15", b.salario(), b.pix(), "100.00");
        lancar(b.pessoa(), "2027-04-01", b.mercado(), b.pix(), "999.00");

        var r = get(LANCAMENTOS + "?mes=2027-03", b.pessoa()).corpo();
        var categorias = r.path("porCategoria");
        assertThat(categorias.size()).isEqualTo(3);
        assertThat(categorias.get(0).path("nome").asString()).isEqualTo("Lazer");
        assertThat(categorias.get(0).path("total").asString()).isEqualTo("7.00");
        assertThat(categorias.get(1).path("total").asString()).isEqualTo("0.30");
        assertThat(categorias.get(2).path("tipo").asString()).isEqualTo("RECEITA");

        var formas = r.path("porFormaPagamento");
        assertThat(formas.size()).isEqualTo(2);
        assertThat(formas.get(0).path("nome").asString()).isEqualTo("Boleto");
        assertThat(formas.get(0).path("despesas").asString()).isEqualTo("0.20");
        assertThat(formas.get(1).path("despesas").asString()).isEqualTo("7.10");
        assertThat(formas.get(1).path("receitas").asString()).isEqualTo("100.00");
    }

    @Test
    void tipoDeCategoriaUsadaNaoMuda() {
        var b = base();
        lancar(b.pessoa(), "2027-03-05", b.mercado(), b.pix(), "1.00");
        var recusa = put(CATEGORIAS + "/" + b.mercado(), b.pessoa(),
                Map.of("nome", "Outro nome", "tipo", "RECEITA", "natureza", "VARIAVEL"));
        assertThat(recusa.status()).isEqualTo(409);
        assertThat(recusa.campo("tipo")).contains("já foi usada");
        assertThat(get(CATEGORIAS + "/" + b.mercado(), b.pessoa()).corpo().path("nome").asString())
                .isEqualTo("Mercado");

        var aceita = put(CATEGORIAS + "/" + b.mercado(), b.pessoa(),
                Map.of("nome", "Feira", "tipo", "DESPESA", "natureza", "FIXA", "peso", 3));
        assertThat(aceita.status()).isEqualTo(200);
        assertThat(get(LANCAMENTOS + "?mes=2027-03", b.pessoa()).corpo().path("lancamentos").get(0)
                .path("categoria").asString()).isEqualTo("Feira");
        // sem uso, o tipo muda
        assertThat(put(CATEGORIAS + "/" + b.salario(), b.pessoa(),
                Map.of("nome", "Salário", "tipo", "GUARDAR", "natureza", "FIXA")).status()).isEqualTo(200);
    }

    /** CAD-08 com uso real. */
    @Test
    void categoriaEFormaUsadasSoSaoExcluidasDepoisDoLancamento() {
        var b = base();
        long id = lancar(b.pessoa(), "2027-03-05", b.mercado(), b.pix(), "1.00");
        for (String url : List.of(CATEGORIAS + "/" + b.mercado(), FORMAS + "/" + b.pix())) {
            var r = delete(url, b.pessoa());
            assertThat(r.status()).isEqualTo(409);
            assertThat(r.mensagem()).contains("Desative");
        }
        delete(LANCAMENTOS + "/" + id, b.pessoa());
        assertThat(delete(CATEGORIAS + "/" + b.mercado(), b.pessoa()).status()).isEqualTo(204);
        assertThat(delete(FORMAS + "/" + b.pix(), b.pessoa()).status()).isEqualTo(204);
    }
}
