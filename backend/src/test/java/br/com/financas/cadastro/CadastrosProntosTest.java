package br.com.financas.cadastro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import br.com.financas.apoio.TesteDeMetas;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

/** CAD-09: categorias e formas de pagamento prontas na conta nova. Hoje é 10/03/2027. */
class CadastrosProntosTest extends TesteDeMetas {

    private static final String CADASTRO = "/api/v1/auth/cadastro";

    private long id(String caminho, Pessoa p, String nome) {
        return ok(caminho, p).valueStream().filter(n -> n.path("nome").asString().equals(nome))
                .findFirst().orElseThrow(() -> new AssertionError("sem " + nome)).path("id").asLong();
    }

    private long contar(String tabela, long usuarioId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + tabela + " WHERE usuario_id = ?", Long.class,
                usuarioId);
    }

    @Test
    void contaNovaRecebeAs14CategoriasEDinheiroEPix() {
        var ana = novaContaComProntos();

        JsonNode categorias = ok(CATEGORIAS, ana);
        assertThat(categorias.valueStream().map(c -> tuple(c.path("nome").asString(), c.path("tipo").asString(),
                c.path("natureza").asString())))
                .containsExactlyInAnyOrder(
                        tuple("Moradia", "DESPESA", "FIXA"),
                        tuple("Água", "DESPESA", "FIXA"),
                        tuple("Luz", "DESPESA", "FIXA"),
                        tuple("Internet e telefone", "DESPESA", "FIXA"),
                        tuple("Alimentação", "DESPESA", "VARIAVEL"),
                        tuple("Transporte", "DESPESA", "VARIAVEL"),
                        tuple("Saúde", "DESPESA", "VARIAVEL"),
                        tuple("Educação", "DESPESA", "VARIAVEL"),
                        tuple("Lazer", "DESPESA", "VARIAVEL"),
                        tuple("Outros", "DESPESA", "VARIAVEL"),
                        tuple("Salário", "RECEITA", "FIXA"),
                        tuple("Outras receitas", "RECEITA", "VARIAVEL"),
                        tuple("Guardar na reserva", "GUARDAR", "VARIAVEL"),
                        tuple("Retirar da reserva", "RETIRAR", "VARIAVEL"));
        assertThat(categorias.valueStream()).allSatisfy(c -> {
            assertThat(c.path("peso").asInt()).isEqualTo(1);
            assertThat(c.path("ativa").asBoolean()).isTrue();
            assertThat(c.path("exemplo").asBoolean()).isFalse();
        });
        assertThat(ok(FORMAS, ana).valueStream()
                .map(f -> tuple(f.path("nome").asString(), f.path("cartao").asBoolean(), f.path("ativa").asBoolean())))
                .containsExactlyInAnyOrder(tuple("Dinheiro", false, true), tuple("Pix", false, true));
    }

    @Test
    void daParaLancarSemCadastrarNada() {
        var ana = novaContaComProntos();

        lancar(ana, "2027-03-05", id(CATEGORIAS, ana, "Alimentação"), id(FORMAS, ana, "Pix"), "25");

        assertThat(ok(PAINEL, ana).path("despesas").asString()).isEqualTo("25.00");
    }

    @Test
    void prontasSeEditamDesativamEExcluemComoAsDemais() {
        var ana = novaContaComProntos();
        long lazer = id(CATEGORIAS, ana, "Lazer");
        long luz = id(CATEGORIAS, ana, "Luz");
        long dinheiro = id(FORMAS, ana, "Dinheiro");

        assertThat(put(CATEGORIAS + "/" + lazer, ana,
                Map.of("nome", "Passeios", "tipo", "DESPESA", "natureza", "VARIAVEL", "peso", 3)).status())
                .isEqualTo(200);
        assertThat(put(FORMAS + "/" + dinheiro, ana, Map.of("nome", "Carteira")).status()).isEqualTo(200);
        assertThat(patch(CATEGORIAS + "/" + lazer + "/situacao", ana, Map.of("ativa", false)).status())
                .isEqualTo(200);
        assertThat(patch(CATEGORIAS + "/" + lazer + "/situacao", ana, Map.of("ativa", true)).status())
                .isEqualTo(200);
        assertThat(delete(CATEGORIAS + "/" + luz, ana).status()).isEqualTo(204);
        assertThat(delete(FORMAS + "/" + dinheiro, ana).status()).isEqualTo(204);

        // a usada não é excluída nem muda de tipo (CAD-08)
        long agua = id(CATEGORIAS, ana, "Água");
        long pix = id(FORMAS, ana, "Pix");
        lancar(ana, "2027-03-05", agua, pix, "10");
        assertThat(delete(CATEGORIAS + "/" + agua, ana).status()).isEqualTo(409);
        assertThat(delete(FORMAS + "/" + pix, ana).status()).isEqualTo(409);
        assertThat(put(CATEGORIAS + "/" + agua, ana,
                Map.of("nome", "Água", "tipo", "RECEITA", "natureza", "FIXA")).status()).isEqualTo(409);
    }

    @Test
    void nomeRepetidoERecusadoEAExcluidaNaoVolta() {
        var ana = novaContaComProntos();
        var corpo = Map.of("nome", " moradia ", "tipo", "DESPESA", "natureza", "FIXA");
        assertThat(post(CATEGORIAS, ana, corpo).status()).isEqualTo(409);
        assertThat(post(FORMAS, ana, Map.of("nome", "PIX")).status()).isEqualTo(409);

        assertThat(delete(CATEGORIAS + "/" + id(CATEGORIAS, ana, "Moradia"), ana).status()).isEqualTo(204);
        var entrada = post("/api/v1/auth/entrar", null, Map.of("email", ana.email(), "senha", SENHA));
        assertThat(entrada.status()).isEqualTo(200);
        assertThat(textos(ok(CATEGORIAS, ana), "nome")).hasSize(13).doesNotContain("Moradia");

        assertThat(post(CATEGORIAS, ana, corpo).status()).isEqualTo(201);
        assertThat(ok(CATEGORIAS, ana).size()).isEqualTo(14);
    }

    @Test
    void contaQueJaExisteNaoRecebeNada() {
        var antiga = novaPessoa(); // sem os cadastros, como uma conta de antes desta versão

        assertThat(post("/api/v1/auth/entrar", null, Map.of("email", antiga.email(), "senha", SENHA)).status())
                .isEqualTo(200);
        ok(PAINEL, antiga);

        assertThat(ok(CATEGORIAS, antiga).size()).isZero();
        assertThat(ok(FORMAS, antiga).size()).isZero();
    }

    @Test
    void cadastroRepetidoOuSimultaneoNaoDeixaContaPelaMetadeNemItensEmDobro() {
        String email = emailNovo();
        var corpo = Map.of("nome", "Ana", "email", email, "senha", SENHA);

        List<Integer> status = IntStream.range(0, 6)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> post(CADASTRO, null, corpo).status()))
                .toList().stream().map(CompletableFuture::join).toList();

        assertThat(status).containsOnlyOnce(201).containsOnly(201, 409);
        assertThat(post(CADASTRO, null, corpo).status()).isEqualTo(409);
        List<Long> contas = jdbc.queryForList("SELECT id FROM usuario WHERE email = ?", Long.class, email);
        assertThat(contas).hasSize(1);
        assertThat(contar("categoria", contas.getFirst())).isEqualTo(14);
        assertThat(contar("forma_pagamento", contas.getFirst())).isEqualTo(2);
        assertThat(contar("configuracao", contas.getFirst())).isEqualTo(1);
    }

    @Test
    void metasDividemOValorEntreAs10DespesasProntas() {
        var ana = novaContaComProntos();
        salvarPlano(ana, plano("5000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "500", "0", 6));

        JsonNode metas = ok(METAS, ana);

        assertThat(textos(metas.path("categorias"), "meta")).hasSize(10).containsOnly("450.00");
        assertThat(metas.path("total").asString()).isEqualTo("4500.00");
    }

    @Test
    void cadaUmSoMexeNaPropriaListaEAExclusaoDaContaNaoDeixaNada() {
        var ana = novaContaComProntos();
        var bruno = novaContaComProntos();
        long daAna = id(CATEGORIAS, ana, "Moradia");

        assertThat(delete(CATEGORIAS + "/" + daAna, bruno).status()).isEqualTo(404);
        assertThat(delete(FORMAS + "/" + id(FORMAS, ana, "Pix"), bruno).status()).isEqualTo(404);
        assertThat(get(CATEGORIAS, null).status()).isEqualTo(401);

        var r = chamar(HttpMethod.DELETE, "/api/v1/auth/conta", ana.token(),
                json.writeValueAsString(Map.of("senha", SENHA)));
        assertThat(r.status()).isEqualTo(204);
        assertThat(contar("categoria", ana.id())).isZero();
        assertThat(contar("forma_pagamento", ana.id())).isZero();
        assertThat(ok(CATEGORIAS, bruno).size()).isEqualTo(14);
    }

    @Test
    void primeiroUsoEAContaSemLancamentoFixoOuParcelamento() {
        var ana = novaContaComProntos();
        long moradia = id(CATEGORIAS, ana, "Moradia");
        long pix = id(FORMAS, ana, "Pix");
        assertThat(ok(PAINEL, ana).path("primeiroUso").asBoolean()).isTrue();

        long lancamento = lancar(ana, "2025-01-05", moradia, pix, "1"); // vale qualquer mês
        assertThat(ok(PAINEL, ana).path("primeiroUso").asBoolean()).isFalse();
        delete(LANCAMENTOS + "/" + lancamento, ana);
        assertThat(ok(PAINEL, ana).path("primeiroUso").asBoolean()).isTrue();

        long umFixo = criar(FIXOS, ana, fixo("Aluguel", moradia, pix, "1", 1, "2030-01", null));
        assertThat(ok(PAINEL, ana).path("primeiroUso").asBoolean()).isFalse();
        delete(FIXOS + "/" + umFixo, ana);

        criar(PARCELAMENTOS, ana, contrato("Sofá", moradia, pix, "1", 2, "2027-03-01", 0));
        assertThat(ok(PAINEL, ana).path("primeiroUso").asBoolean()).isFalse();
        assertThat(ok(PAINEL, novaContaComProntos()).path("primeiroUso").asBoolean()).isTrue();
    }

    @Test
    void exemplosNaoSeConfundemComAsProntasENaoContam() {
        var ana = novaContaComProntos();

        assertThat(post("/api/v1/exemplos", ana, Map.of()).status()).isEqualTo(204);

        for (String caminho : new String[] {CATEGORIAS, FORMAS}) {
            assertThat(ok(caminho, ana).valueStream().filter(n -> n.path("exemplo").asBoolean()))
                    .isNotEmpty()
                    .allSatisfy(n -> assertThat(n.path("nome").asString()).endsWith("(exemplo)"));
        }
        var painel = ok(PAINEL, ana);
        assertThat(painel.path("primeiroUso").asBoolean()).isTrue();
        assertThat(painel.path("despesas").asString()).isEqualTo("0.00");
        assertThat(painel.path("atencao").path("faturas").size()).isZero();
        assertThat(painel.path("atencao").path("atrasadas").size()).isZero();
    }
}
