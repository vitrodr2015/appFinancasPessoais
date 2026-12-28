package br.com.financas.formapagamento;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeIntegracao;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** CAD-02, CAD-08 e RT03. */
class FormaPagamentoTest extends TesteDeIntegracao {

    private static final String URL = "/api/v1/formas-pagamento";

    private long criar(Pessoa p, String nome) {
        var r = post(URL, p, Map.of("nome", nome));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }

    @Test
    void criaListaEditaDesativaEExclui() {
        var ana = novaPessoa();
        long id = criar(ana, "Dinheiro");
        assertThat(put(URL + "/" + id, ana, Map.of("nome", "Pix")).corpo().path("nome").asString()).isEqualTo("Pix");
        assertThat(get(URL, ana).corpo().get(0).path("nome").asString()).isEqualTo("Pix");
        assertThat(patch(URL + "/" + id + "/situacao", ana, Map.of("ativa", false)).corpo().path("ativa").asBoolean())
                .isFalse();
        assertThat(get(URL + "/" + id, ana).corpo().path("ativa").asBoolean()).isFalse();
        assertThat(delete(URL + "/" + id, ana).status()).isEqualTo(204);
        assertThat(get(URL, ana).corpo().size()).isZero();
    }

    @Test
    void nomeInvalidoOuRepetido() {
        var ana = novaPessoa();
        criar(ana, "Cartão  Débito");
        assertThat(post(URL, ana, Map.of("nome", " cartao debito ")).status()).isEqualTo(409);
        long outra = criar(ana, "Pix");
        assertThat(put(URL + "/" + outra, ana, Map.of("nome", "CARTÃO DÉBITO")).status()).isEqualTo(409);
        assertThat(post(URL, ana, "{}").campo("nome")).isEqualTo("Informe o nome.");
        assertThat(post(URL, ana, Map.of("nome", "  ")).status()).isEqualTo(400);
        assertThat(post(URL, ana, Map.of("nome", "x".repeat(61))).campo("nome")).contains("60");
        assertThat(post(URL, ana, "{\"nome\":").status()).isEqualTo(400);
        criar(novaPessoa(), "Pix");
    }

    @Test
    void outroUsuarioNaoVeNemAlteraNada() {
        var ana = novaPessoa();
        var bruno = novaPessoa();
        long id = criar(ana, "Pix");
        assertThat(get(URL, bruno).corpo().size()).isZero();
        assertThat(get(URL + "/" + id, bruno).status()).isEqualTo(404);
        assertThat(put(URL + "/" + id, bruno, Map.of("nome", "Invadida")).status()).isEqualTo(404);
        assertThat(patch(URL + "/" + id + "/situacao", bruno, Map.of("ativa", false)).status()).isEqualTo(404);
        assertThat(delete(URL + "/" + id, bruno).status()).isEqualTo(404);
        var daAna = get(URL + "/" + id, ana).corpo();
        assertThat(daAna.path("nome").asString()).isEqualTo("Pix");
        assertThat(daAna.path("ativa").asBoolean()).isTrue();
    }

    @Test
    void formaUsadaNaoEExcluidaMasPodeSerDesativada() {
        var ana = novaPessoa();
        long id = criar(ana, "Pix");
        jdbc.execute("CREATE TABLE uso_simulado_forma (forma_id BIGINT NOT NULL,"
                + " FOREIGN KEY (forma_id) REFERENCES forma_pagamento (id) ON DELETE RESTRICT)");
        try {
            jdbc.update("INSERT INTO uso_simulado_forma VALUES (?)", id);
            var r = delete(URL + "/" + id, ana);
            assertThat(r.status()).isEqualTo(409);
            assertThat(r.mensagem()).contains("Desative");
            assertThat(patch(URL + "/" + id + "/situacao", ana, Map.of("ativa", false)).status()).isEqualTo(200);
        } finally {
            jdbc.execute("DROP TABLE uso_simulado_forma");
        }
    }
}
