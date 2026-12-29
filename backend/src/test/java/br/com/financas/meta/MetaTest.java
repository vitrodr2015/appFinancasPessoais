package br.com.financas.meta;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeMetas;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;

/** MET-05 a MET-07, com RN09 a RN11 pela API. */
class MetaTest extends TesteDeMetas {

    private JsonNode metas(Pessoa p, String mes) {
        return ok(METAS + "?mes=" + mes, p);
    }

    @Test
    void sugereAsMetasPelosPesos() {
        var b = base();
        var p = b.pessoa();
        long casa = despesa(p, "Casa", 4, "FIXA");
        long mercado = despesa(p, "Mercado", 3, "VARIAVEL");
        long lazer = despesa(p, "Lazer", 2, "VARIAVEL");
        // a categoria "Contas" da base tem peso 1: fica de fora
        patch(CATEGORIAS + "/" + b.contas() + "/situacao", p, Map.of("ativa", false));
        salvarPlano(p, plano("4500", "VALOR_FIXO", "RESERVA_PRIMEIRO", "0", "0", 6));

        var marco = metas(p, "2027-03");
        assertThat(marco.path("mes").asString()).isEqualTo("2027-03");
        assertThat(marco.path("renda").asString()).isEqualTo("4500.00");
        assertThat(marco.path("rendaDasReceitasFixas").asBoolean()).isFalse();
        assertThat(marco.path("aporte").asString()).isEqualTo("0.00");
        assertThat(marco.path("disponivel").asString()).isEqualTo("4500.00");
        assertThat(marco.path("total").asString()).isEqualTo("4500.00");
        assertThat(textos(marco.path("categorias"), "categoria")).containsExactly("Casa", "Lazer", "Mercado");
        assertThat(da(marco, casa).path("meta").asString()).isEqualTo("2000.00");
        assertThat(da(marco, mercado).path("meta").asString()).isEqualTo("1500.00");
        assertThat(da(marco, lazer).path("meta").asString()).isEqualTo("1000.00");
        assertThat(da(marco, lazer).path("editada").asBoolean()).isFalse();
        // nenhuma sugestão é gravada
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM meta_categoria WHERE usuario_id = ?", Long.class,
                p.id())).isZero();
    }

    @Test
    void rendaEAporteSeguemRN09eRN10() {
        var b = base();
        var p = b.pessoa();
        criar(FIXOS, p, fixo("Salário", b.salario(), b.pix(), "5000", 5, "2027-03", null));
        criar(FIXOS, p, fixo("Aluguel", b.contas(), b.pix(), "2000", 10, "2027-03", null));
        criar(PARCELAMENTOS, p, contrato("Sofá", b.contas(), b.pix(), "1000", 2, "2027-03-20", 0));
        // lançamento avulso não é receita nem despesa fixa
        lancarComo(p, "Extra", "2027-03-02", b.salario(), b.pix(), "900");
        lancarComo(p, "Feira", "2027-03-02", b.contas(), b.pix(), "900");

        salvarPlano(p, plano("4500", "PERCENTUAL", "RESERVA_PRIMEIRO", "10", "0", 6));
        var marco = metas(p, "2027-03");
        assertThat(marco.path("renda").asString()).isEqualTo("5000.00");
        assertThat(marco.path("rendaDasReceitasFixas").asBoolean()).isTrue();
        assertThat(marco.path("aporte").asString()).isEqualTo("500.00");
        assertThat(marco.path("disponivel").asString()).isEqualTo("4500.00");

        salvarPlano(p, plano("4500", "PERCENTUAL", "CONTAS_PRIMEIRO", "10", "0", 6));
        assertThat(metas(p, "2027-03").path("aporte").asString()).isEqualTo("200.00");

        // antes do início dos fixos vale a renda informada, e não há o que descontar
        var fevereiro = metas(p, "2027-02");
        assertThat(fevereiro.path("renda").asString()).isEqualTo("4500.00");
        assertThat(fevereiro.path("aporte").asString()).isEqualTo("450.00");
        assertThat(fevereiro.path("parcelas").asString()).isEqualTo("0.00");
    }

    @Test
    void valeOValorDoLancamentoQueTrocouOFixoOuAParcela() {
        var b = base();
        var p = b.pessoa();
        criar(FIXOS, p, fixo("Salário", b.salario(), b.pix(), "5000", 5, "2027-03", null));
        criar(FIXOS, p, fixo("Aluguel", b.contas(), b.pix(), "2000", 10, "2027-03", null));
        criar(PARCELAMENTOS, p, contrato("Sofá", b.contas(), b.pix(), "1000", 2, "2027-03-20", 0));
        lancarComo(p, "salario", "2027-03-05", b.salario(), b.pix(), "3000");
        lancarComo(p, "salario", "2027-03-20", b.salario(), b.pix(), "2500");
        lancarComo(p, "aluguel", "2027-03-05", b.contas(), b.pix(), "2100");
        lancarComo(p, "sofa 1/2", "2027-03-05", b.contas(), b.pix(), "1100");
        salvarPlano(p, plano("0", "PERCENTUAL", "CONTAS_PRIMEIRO", "10", "0", 6));

        var marco = metas(p, "2027-03");
        assertThat(marco.path("renda").asString()).isEqualTo("5500.00");
        // 5500 − 2100 − 1100 = 2300
        assertThat(marco.path("aporte").asString()).isEqualTo("230.00");
        assertThat(marco.path("parcelas").asString()).isEqualTo("1100.00");
    }

    @Test
    void parcelaEFixoNoCartaoContamNoMesDaFatura() {
        var b = base();
        var p = b.pessoa();
        long azul = cartao(p, "Azul", 5, 12);
        criar(PARCELAMENTOS, p, contrato("Sofá", b.contas(), azul, "300", 2, "2027-12-20", 0));
        assertThat(metas(p, "2027-12").path("parcelas").asString()).isEqualTo("0.00");
        assertThat(metas(p, "2028-01").path("parcelas").asString()).isEqualTo("300.00");
        assertThat(metas(p, "2028-02").path("parcelas").asString()).isEqualTo("300.00");
    }

    @Test
    void editaUmaMetaSemRedistribuirEVoltaASugerida() {
        var b = base();
        var p = b.pessoa();
        long lazer = despesa(p, "Lazer", 1, "VARIAVEL");
        salvarPlano(p, plano("1000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "0", "0", 6));

        var editado = put(METAS, p, meta(lazer, "2027-03", "800.10"));
        assertThat(editado.status()).as(editado.texto()).isEqualTo(200);
        assertThat(da(editado.corpo(), lazer).path("meta").asString()).isEqualTo("800.10");
        assertThat(da(editado.corpo(), lazer).path("sugerida").asString()).isEqualTo("500.00");
        assertThat(da(editado.corpo(), lazer).path("editada").asBoolean()).isTrue();
        assertThat(da(editado.corpo(), b.contas()).path("meta").asString()).isEqualTo("500.00");
        assertThat(editado.corpo().path("total").asString()).isEqualTo("1300.10");
        assertThat(da(metas(p, "2027-04"), lazer).path("meta").asString()).isEqualTo("500.00");

        // alterar de novo, inclusive para zero, usa o mesmo registro
        assertThat(da(put(METAS, p, meta(lazer, "2027-03", "0")).corpo(), lazer).path("meta").asString())
                .isEqualTo("0.00");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM meta_categoria WHERE usuario_id = ?", Long.class,
                p.id())).isEqualTo(1);

        String volta = METAS + "?categoriaId=" + lazer + "&mes=2027-03";
        assertThat(delete(volta, p).status()).isEqualTo(204);
        assertThat(da(metas(p, "2027-03"), lazer).path("meta").asString()).isEqualTo("500.00");
        assertThat(delete(volta, p).status()).isEqualTo(404);
    }

    @Test
    void categoriaDesativadaSoRecebeAlteracaoSeJaTinhaMeta() {
        var b = base();
        var p = b.pessoa();
        long lazer = despesa(p, "Lazer", 1, "VARIAVEL");
        put(METAS, p, meta(lazer, "2027-03", "80"));
        patch(CATEGORIAS + "/" + lazer + "/situacao", p, Map.of("ativa", false));

        var marco = metas(p, "2027-03");
        assertThat(da(marco, lazer).path("ativa").asBoolean()).isFalse();
        assertThat(da(marco, lazer).path("sugerida").asString()).isEqualTo("0.00");
        assertThat(marco.path("total").asString()).isEqualTo("80.00");
        assertThat(put(METAS, p, meta(lazer, "2027-03", "90")).status()).isEqualTo(200);
        assertThat(put(METAS, p, meta(lazer, "2027-04", "90")).campo("categoriaId")).contains("desativada");
        assertThat(textos(metas(p, "2027-04").path("categorias"), "categoria")).containsExactly("Contas");
    }

    @Test
    void totaisDoAnoSaoASomaDosDozeMeses() {
        var b = base();
        var p = b.pessoa();
        long lazer = despesa(p, "Lazer", 2, "VARIAVEL");
        criar(FIXOS, p, fixo("Salário", b.salario(), b.pix(), "1000.01", 5, "2027-07", null));
        criar(PARCELAMENTOS, p, contrato("Sofá", b.contas(), b.pix(), "33.33", 3, "2027-11-30", 0));
        salvarPlano(p, plano("500.50", "PERCENTUAL", "RESERVA_PRIMEIRO", "10", "0", 6));
        put(METAS, p, meta(lazer, "2027-02", "7.77"));

        var ano = ok(METAS + "/ano?ano=2027", p);
        assertThat(ano.path("ano").asInt()).isEqualTo(2027);
        var meses = ano.path("meses");
        assertThat(meses.size()).isEqualTo(12);
        assertThat(meses.get(0).path("mes").asString()).isEqualTo("2027-01");
        assertThat(meses.get(11).path("mes").asString()).isEqualTo("2027-12");
        assertThat(textos(meses, "parcelas")).containsExactly("0.00", "0.00", "0.00", "0.00", "0.00", "0.00",
                "0.00", "0.00", "0.00", "0.00", "33.33", "33.33");
        for (String campo : new String[] {"metas", "parcelas", "aporte", "renda"}) {
            BigDecimal soma = BigDecimal.ZERO;
            for (JsonNode mes : meses) {
                soma = soma.add(new BigDecimal(mes.path(campo).asString()));
                assertThat(mes.path(campo).asString()).as(campo)
                        .isEqualTo(metas(p, mes.path("mes").asString()).path(campo.equals("metas") ? "total" : campo)
                                .asString());
            }
            assertThat(new BigDecimal(ano.path("total").path(campo).asString())).as(campo)
                    .isEqualByComparingTo(soma);
        }
    }

    @Test
    void semAnoOuMesUsaOAtual() {
        var p = novaPessoa();
        assertThat(ok(METAS, p).path("mes").asString()).isEqualTo("2027-03");
        relogio.fixar(Instant.parse("2028-01-01T01:00:00Z"));
        var token = post("/api/v1/auth/entrar", null, Map.of("email", p.email(), "senha", SENHA))
                .corpo().path("token").asString();
        var logada = new Pessoa(p.id(), p.email(), token);
        // 01:00 UTC de 1º de janeiro ainda é dezembro no Brasil
        assertThat(ok(METAS, logada).path("mes").asString()).isEqualTo("2027-12");
        assertThat(ok(METAS + "/ano", logada).path("ano").asInt()).isEqualTo(2027);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "1999", "2103", "20270", "-1"})
    void anoInvalidoDa400(String ano) {
        var r = get(METAS + "/ano?ano=" + ano, novaPessoa());
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("ano")).isNotBlank();
    }

    @Test
    void recusaMetaInvalida() {
        var b = base();
        var p = b.pessoa();
        assertThat(get(METAS + "?mes=2027-13", p).campo("mes")).isNotBlank();
        var vazio = put(METAS, p, Map.of());
        assertThat(vazio.status()).isEqualTo(400);
        assertThat(vazio.campo("categoriaId")).isNotBlank();
        assertThat(vazio.campo("mes")).isNotBlank();
        assertThat(vazio.campo("valor")).isNotBlank();
        assertThat(put(METAS, p, meta(b.contas(), "2027-13", "1")).campo("mes")).isNotBlank();
        assertThat(put(METAS, p, meta(b.contas(), "2027-03", "-1")).campo("valor")).contains("negativo");
        assertThat(put(METAS, p, meta(b.contas(), "2027-03", "1.001")).campo("valor")).contains("2 casas");
        var receita = put(METAS, p, meta(b.salario(), "2027-03", "1"));
        assertThat(receita.status()).isEqualTo(400);
        assertThat(receita.campo("categoriaId")).contains("Despesa");
        assertThat(delete(METAS + "?mes=2027-03", p).status()).isEqualTo(400);
    }

    @Test
    void semAutenticacaoDa401() {
        assertThat(get(METAS, null).status()).isEqualTo(401);
        assertThat(get(METAS + "/ano", null).status()).isEqualTo(401);
        assertThat(put(METAS, null, meta(1, "2027-03", "1")).status()).isEqualTo(401);
        assertThat(delete(METAS + "?categoriaId=1&mes=2027-03", null).status()).isEqualTo(401);
    }

    @Test
    void naoVeNemAlteraMetasDeOutroUsuario() {
        var b = base();
        var bruno = novaPessoa();
        put(METAS, b.pessoa(), meta(b.contas(), "2027-03", "123"));

        assertThat(metas(bruno, "2027-03").path("categorias").size()).isZero();
        assertThat(ok(METAS + "/ano?ano=2027", bruno).path("total").path("metas").asString()).isEqualTo("0.00");
        var gravar = put(METAS, bruno, meta(b.contas(), "2027-03", "1"));
        assertThat(gravar.status()).isEqualTo(400);
        assertThat(gravar.campo("categoriaId")).isNotBlank();
        assertThat(delete(METAS + "?categoriaId=" + b.contas() + "&mes=2027-03", bruno).status()).isEqualTo(404);
        assertThat(da(metas(b.pessoa(), "2027-03"), b.contas()).path("meta").asString()).isEqualTo("123.00");
    }

    @Test
    void metaEditadaBloqueiaExclusaoEMudancaDeTipo() {
        var b = base();
        var p = b.pessoa();
        put(METAS, p, meta(b.contas(), "2027-03", "1"));
        assertThat(delete(CATEGORIAS + "/" + b.contas(), p).status()).isEqualTo(409);
        var tipo = put(CATEGORIAS + "/" + b.contas(), p,
                Map.of("nome", "Contas", "tipo", "RECEITA", "natureza", "VARIAVEL"));
        assertThat(tipo.status()).isEqualTo(409);
        assertThat(tipo.campo("tipo")).isNotBlank();

        delete(METAS + "?categoriaId=" + b.contas() + "&mes=2027-03", p);
        assertThat(delete(CATEGORIAS + "/" + b.contas(), p).status()).isEqualTo(204);
    }
}
