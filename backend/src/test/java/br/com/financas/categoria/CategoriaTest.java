package br.com.financas.categoria;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeIntegracao;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** CAD-01, CAD-07, CAD-08 e RT03. */
class CategoriaTest extends TesteDeIntegracao {

    private static final String URL = "/api/v1/categorias";

    private Map<String, Object> dados(String nome, String tipo, String natureza, Object peso) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", nome);
        m.put("tipo", tipo);
        m.put("natureza", natureza);
        if (peso != null) {
            m.put("peso", peso);
        }
        return m;
    }

    private long criar(Pessoa p, String nome) {
        var r = post(URL, p, dados(nome, "DESPESA", "VARIAVEL", null));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }

    @ParameterizedTest
    @CsvSource({"DESPESA,FIXA", "RECEITA,VARIAVEL", "GUARDAR,FIXA", "RETIRAR,VARIAVEL"})
    void criaCadaTipoENatureza(String tipo, String natureza) {
        var ana = novaPessoa();
        var r = post(URL, ana, dados("Teste", tipo, natureza, null));
        assertThat(r.status()).isEqualTo(201);
        assertThat(r.corpo().path("tipo").asString()).isEqualTo(tipo);
        assertThat(r.corpo().path("natureza").asString()).isEqualTo(natureza);
        assertThat(r.corpo().path("peso").asInt()).isEqualTo(1);
        assertThat(r.corpo().path("ativa").asBoolean()).isTrue();
        assertThat(r.corpo().has("usuarioId")).isFalse();
        assertThat(get(URL, ana).corpo().size()).isEqualTo(1);
    }

    @Test
    void editaEDefinePeso() {
        var ana = novaPessoa();
        long id = criar(ana, "Lazer");
        var r = put(URL + "/" + id, ana, dados("Diversão", "DESPESA", "FIXA", 4));
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.corpo().path("nome").asString()).isEqualTo("Diversão");
        assertThat(r.corpo().path("peso").asInt()).isEqualTo(4);
        assertThat(put(URL + "/" + id, ana, dados("Diversão", "DESPESA", "FIXA", null)).corpo().path("peso").asInt())
                .as("sem informar, mantém").isEqualTo(4);
        assertThat(put(URL + "/" + id, ana, dados("Diversão", "DESPESA", "FIXA", 0)).corpo().path("peso").asInt())
                .isZero();
        assertThat(put(URL + "/" + id, ana, dados("Diversão", "RECEITA", "FIXA", 9)).corpo().path("peso").asInt())
                .as("peso só existe em despesa").isEqualTo(1);
        assertThat(get(URL + "/" + id, ana).corpo().path("tipo").asString()).isEqualTo("RECEITA");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "1001", "1.5", "4.0", "\"4\"", "\"texto\"", "true", "99999999999999999999", "{}"})
    void pesoInvalidoDa400(String peso) {
        var ana = novaPessoa();
        var r = post(URL, ana, "{\"nome\":\"A\",\"tipo\":\"DESPESA\",\"natureza\":\"FIXA\",\"peso\":" + peso + "}");
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("peso")).isNotBlank();
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"OUTRO\"", "0", "\"\"", "[]"})
    void tipoInvalidoDa400(String tipo) {
        var ana = novaPessoa();
        var r = post(URL, ana, "{\"nome\":\"A\",\"tipo\":" + tipo + ",\"natureza\":\"FIXA\"}");
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("tipo")).isNotBlank();
    }

    @Test
    void camposObrigatoriosENomeLongo() {
        var ana = novaPessoa();
        var vazio = post(URL, ana, "{}");
        assertThat(vazio.status()).isEqualTo(400);
        assertThat(vazio.campo("nome")).isEqualTo("Informe o nome.");
        assertThat(vazio.campo("tipo")).isEqualTo("Escolha o tipo.");
        assertThat(vazio.campo("natureza")).isEqualTo("Escolha a natureza.");
        assertThat(post(URL, ana, dados("   ", "DESPESA", "FIXA", null)).campo("nome")).isEqualTo("Informe o nome.");
        assertThat(post(URL, ana, dados("x".repeat(61), "DESPESA", "FIXA", null)).campo("nome")).contains("60");
        assertThat(post(URL, ana, dados("x".repeat(5000), "DESPESA", "FIXA", null)).status()).isEqualTo(400);
        // 60 caracteres que crescem ao serem decompostos ainda cabem no banco
        for (String letra : new String[] {"é", "한", "\u0390", "😀", "İ", "ﷺ"}) {
            String nome = letra.repeat(60 / letra.length());
            assertThat(post(URL, ana, dados(nome, "DESPESA", "FIXA", null)).status()).as(letra).isEqualTo(201);
        }
    }

    @Test
    void nomeNaoRepeteIgnorandoMaiusculasAcentosEEspacos() {
        var ana = novaPessoa();
        criar(ana, "Água");
        criar(ana, "Conta de Luz");
        long outra = criar(ana, "Gás");
        for (String repetido : new String[] {"agua", " ÁGUA ", "conta   de  luz"}) {
            var r = post(URL, ana, dados(repetido, "RECEITA", "FIXA", null));
            assertThat(r.status()).as(repetido).isEqualTo(409);
            assertThat(r.campo("nome")).contains("já tem uma categoria");
        }
        assertThat(put(URL + "/" + outra, ana, dados("agua", "DESPESA", "FIXA", null)).status()).isEqualTo(409);
        assertThat(get(URL + "/" + outra, ana).corpo().path("nome").asString()).isEqualTo("Gás");
        // corrigir só a grafia do próprio nome é permitido
        assertThat(put(URL + "/" + outra, ana, dados("GAS", "DESPESA", "FIXA", null)).status()).isEqualTo(200);

        criar(novaPessoa(), "Água");
    }

    @Test
    void criacoesSimultaneasDoMesmoNomeSoGravamUma() throws Exception {
        var ana = novaPessoa();
        var largada = new CountDownLatch(1);
        List<Callable<Integer>> tarefas = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            tarefas.add(() -> {
                largada.await();
                return post(URL, ana, dados("Água", "DESPESA", "FIXA", null)).status();
            });
        }
        try (var executor = Executors.newFixedThreadPool(8)) {
            var futuros = tarefas.stream().map(executor::submit).toList();
            largada.countDown();
            var status = new ArrayList<Integer>();
            for (var f : futuros) {
                status.add(f.get());
            }
            assertThat(status).containsOnly(201, 409).containsOnlyOnce(201);
        }
    }

    @Test
    void outroUsuarioNaoVeNemAlteraNada() {
        var ana = novaPessoa();
        var bruno = novaPessoa();
        long id = criar(ana, "Mercado");

        assertThat(get(URL, bruno).corpo().size()).isZero();
        assertThat(get(URL + "/" + id, bruno).status()).isEqualTo(404);
        assertThat(put(URL + "/" + id, bruno, dados("Invadida", "RECEITA", "FIXA", null)).status()).isEqualTo(404);
        assertThat(patch(URL + "/" + id + "/situacao", bruno, Map.of("ativa", false)).status()).isEqualTo(404);
        assertThat(delete(URL + "/" + id, bruno).status()).isEqualTo(404);

        // id e dono enviados no corpo são ignorados
        Map<String, Object> corpo = dados("Do Bruno", "DESPESA", "FIXA", null);
        corpo.put("id", id);
        corpo.put("usuarioId", ana.id());
        corpo.put("ativa", false);
        var criada = post(URL, bruno, corpo);
        assertThat(criada.status()).isEqualTo(201);
        assertThat(criada.corpo().path("id").asLong()).isNotEqualTo(id);
        assertThat(criada.corpo().path("ativa").asBoolean()).isTrue();

        var daAna = get(URL, ana).corpo();
        assertThat(daAna.size()).isEqualTo(1);
        assertThat(daAna.get(0).path("nome").asString()).isEqualTo("Mercado");
        assertThat(daAna.get(0).path("ativa").asBoolean()).isTrue();
    }

    @Test
    void desativaReativaEExcluiQuandoNaoUsada() {
        var ana = novaPessoa();
        long id = criar(ana, "Mercado");
        String situacao = URL + "/" + id + "/situacao";
        assertThat(patch(situacao, ana, Map.of("ativa", false)).corpo().path("ativa").asBoolean()).isFalse();
        assertThat(get(URL, ana).corpo().get(0).path("ativa").asBoolean()).isFalse();
        assertThat(patch(situacao, ana, Map.of("ativa", true)).corpo().path("ativa").asBoolean()).isTrue();
        assertThat(patch(situacao, ana, "{}").campo("ativa")).isNotBlank();
        assertThat(patch(situacao, ana, "{\"ativa\":\"sim\"}").status()).isEqualTo(400);

        assertThat(delete(URL + "/" + id, ana).status()).isEqualTo(204);
        assertThat(get(URL + "/" + id, ana).status()).isEqualTo(404);
        assertThat(delete(URL + "/" + id, ana).status()).isEqualTo(404);
    }

    /** CAD-08: qualquer tabela que referencie a categoria impede a exclusão. */
    @Test
    void categoriaUsadaNaoEExcluidaMasPodeSerDesativada() {
        var ana = novaPessoa();
        long id = criar(ana, "Mercado");
        jdbc.execute("CREATE TABLE uso_simulado (categoria_id BIGINT NOT NULL,"
                + " FOREIGN KEY (categoria_id) REFERENCES categoria (id))");
        try {
            jdbc.update("INSERT INTO uso_simulado VALUES (?)", id);
            var r = delete(URL + "/" + id, ana);
            assertThat(r.status()).isEqualTo(409);
            assertThat(r.mensagem()).contains("Desative");
            assertThat(get(URL + "/" + id, ana).status()).isEqualTo(200);
            assertThat(patch(URL + "/" + id + "/situacao", ana, Map.of("ativa", false)).status()).isEqualTo(200);
        } finally {
            jdbc.execute("DROP TABLE uso_simulado");
        }
    }
}
