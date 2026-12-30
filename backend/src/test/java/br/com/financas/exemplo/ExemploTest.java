package br.com.financas.exemplo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeMetas;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

/** VIS-10 e RN14. Hoje é 10/03/2027. */
class ExemploTest extends TesteDeMetas {

    private static final String EXEMPLOS = "/api/v1/exemplos";
    private static final List<String> TABELAS =
            List.of("categoria", "forma_pagamento", "lancamento", "fixo", "parcelamento");

    private void adicionar(Pessoa p) {
        var r = post(EXEMPLOS, p, Map.of());
        assertThat(r.status()).as(r.texto()).isEqualTo(204);
    }

    private List<Long> linhas(Pessoa p, boolean exemplo) {
        return TABELAS.stream()
                .map(t -> jdbc.queryForObject(
                        "SELECT COUNT(*) FROM " + t + " WHERE usuario_id = ? AND exemplo = ?", Long.class,
                        p.id(), exemplo))
                .toList();
    }

    /** Todos os textos de dinheiro da resposta que não são zero. */
    private static List<String> valoresDiferentesDeZero(JsonNode no) {
        List<String> achados = new ArrayList<>();
        no.properties().forEach(campo -> {
            JsonNode valor = campo.getValue();
            if (valor.isString() && valor.asString().matches("-?\\d+\\.\\d+") && !valor.asString().matches("0\\.0+")) {
                achados.add(campo.getKey() + "=" + valor.asString());
            }
            achados.addAll(emLista(valor));
        });
        return achados;
    }

    private static List<String> emLista(JsonNode no) {
        if (no.isObject()) {
            return valoresDiferentesDeZero(no);
        }
        return no.isArray() ? no.valueStream().flatMap(n -> emLista(n).stream()).toList() : List.of();
    }

    private static boolean todosDeExemplo(JsonNode lista) {
        return !lista.isEmpty() && lista.valueStream().allMatch(n -> n.path("exemplo").asBoolean());
    }

    private long primeiro(String caminho, Pessoa p) {
        return ok(caminho, p).valueStream().filter(n -> n.path("exemplo").asBoolean()).findFirst().orElseThrow()
                .path("id").asLong();
    }

    @Test
    void contaNovaNaoTemExemplosEElesAparecemMarcadosQuandoPedidos() {
        var ana = novaPessoa();
        assertThat(linhas(ana, true)).containsOnly(0L);
        assertThat(ok(PAINEL, ana).path("primeiroUso").asBoolean()).isTrue();
        assertThat(ok(PAINEL, ana).path("temExemplos").asBoolean()).isFalse();

        adicionar(ana);

        var painel = ok(PAINEL, ana);
        assertThat(painel.path("temExemplos").asBoolean()).isTrue();
        assertThat(painel.path("primeiroUso").asBoolean()).isTrue();
        assertThat(todosDeExemplo(painel.path("recentes"))).isTrue();
        assertThat(todosDeExemplo(painel.path("automaticos"))).isTrue();
        assertThat(todosDeExemplo(ok(CATEGORIAS, ana))).isTrue();
        assertThat(todosDeExemplo(ok(FORMAS, ana))).isTrue();
        assertThat(todosDeExemplo(ok(LANCAMENTOS, ana).path("lancamentos"))).isTrue();
        assertThat(todosDeExemplo(ok(LANCAMENTOS, ana).path("automaticos"))).isTrue();
        assertThat(todosDeExemplo(ok(FIXOS, ana).path("fixos"))).isTrue();
        assertThat(todosDeExemplo(ok(PARCELAMENTOS, ana))).isTrue();
    }

    @Test
    void usuarioNovoComExemplosVeTodosOsTotaisEmZero() {
        var ana = novaPessoa();
        adicionar(ana);
        salvarPlano(ana, plano("0", "PERCENTUAL", "CONTAS_PRIMEIRO", "10", "0", 6));

        for (String mes : new String[] {"2027-03", "2027-04", "2027-06"}) {
            var painel = ok(PAINEL + "?mes=" + mes, ana);
            assertThat(painel.path("quantidade").asInt()).isZero();
            assertThat(painel.path("faturas").size()).isZero();
            assertThat(painel.path("divida").path("contratos").asInt()).isZero();
            assertThat(painel.path("despesasPorCategoria").size()).isZero();
            assertThat(painel.path("indicadores").path("categorias").size()).isZero();
            // as listas mostram os exemplos com os valores deles; o resto da resposta é conta
            var contas = (tools.jackson.databind.node.ObjectNode) painel;
            contas.remove("recentes");
            contas.remove("automaticos");
            assertThat(valoresDiferentesDeZero(contas)).isEmpty();
            assertThat(valoresDiferentesDeZero(ok(METAS + "?mes=" + mes, ana))).isEmpty();
            var conferencia = ok(CONFERENCIA + "?mes=" + mes, ana);
            assertThat(conferencia.path("categorias").size()).isZero();
            assertThat(valoresDiferentesDeZero(conferencia)).isEmpty();
        }
        assertThat(ok(LANCAMENTOS, ana).path("porCategoria").size()).isZero();
        assertThat(ok(LANCAMENTOS, ana).path("porFormaPagamento").size()).isZero();
        assertThat(valoresDiferentesDeZero(ok("/api/v1/relatorios?ano=2027", ana))).isEmpty();
        assertThat(ok("/api/v1/relatorios?ano=2027", ana).path("categorias").size()).isZero();
        assertThat(valoresDiferentesDeZero(ok(METAS + "/ano?ano=2027", ana))).isEmpty();
    }

    @Test
    void exemplosNaoMudamAsContasDosRegistrosReais() {
        var ana = novaPessoa();
        var bruno = novaPessoa();
        adicionar(ana);
        // Ana e Bruno fazem os mesmos cadastros, com os nomes dos exemplos; só a Ana tem exemplos
        for (var p : List.of(ana, bruno)) {
            long mercado = despesa(p, "Mercado", 1, "VARIAVEL");
            long moradia = despesa(p, "Moradia", 1, "FIXA");
            long conta = forma(p, "Conta corrente");
            for (int i = 1; i <= 5; i++) {
                cartao(p, i == 1 ? "Cartão da casa" : "Cartão " + i, 5, 12);
            }
            salvarPlano(p, plano("1000", "PERCENTUAL", "CONTAS_PRIMEIRO", "10", "0", 6));
            lancarComo(p, "Antiga", "2027-02-01", mercado, conta, "90");
            // mesmo nome de um lançamento de exemplo: o fixo continua contando
            criar(FIXOS, p, fixo("Compras da semana", moradia, conta, "70", 5, "2027-03", null));
            // mesmo nome de uma parcela de exemplo
            criar(PARCELAMENTOS, p, contrato("Geladeira", moradia, conta, "30", 10, "2027-03-01", 0));
        }

        var daAna = ok(PAINEL, ana);
        var doBruno = ok(PAINEL, bruno);
        for (String campo : new String[] {"receitas", "despesas", "saldo", "reservaDoMes"}) {
            assertThat(daAna.path(campo)).isEqualTo(doBruno.path(campo));
        }
        assertThat(daAna.path("despesas").asString()).isEqualTo("100.00");
        assertThat(daAna.path("divida").path("saldo").asString()).isEqualTo("300.00");
        assertThat(daAna.path("indicadores").path("metaDeGastos")).isEqualTo(doBruno.path("indicadores")
                .path("metaDeGastos"));
        assertThat(daAna.path("indicadores").path("reserva")).isEqualTo(doBruno.path("indicadores").path("reserva"));
        assertThat(textos(ok(METAS, ana).path("categorias"), "meta"))
                .isEqualTo(textos(ok(METAS, bruno).path("categorias"), "meta"));
        assertThat(ok(PAINEL, ana).path("primeiroUso").asBoolean()).isFalse();
        // sem faturas a mais: só os 5 cartões do usuário
        assertThat(daAna.path("faturas").size()).isEqualTo(5);
    }

    @Test
    void lancamentoRealNaoTrocaOExemploNemMostraComoTrocado() {
        var ana = novaPessoa();
        adicionar(ana);
        long contas = despesa(ana, "Contas", 1, "FIXA");
        long pix = forma(ana, "Pix");
        lancarComo(ana, "Aluguel", "2027-03-10", contas, pix, "950");

        assertThat(textos(ok(LANCAMENTOS, ana).path("automaticos"), "descricao")).contains("Aluguel");
        assertThat(ok(FIXOS, ana).path("fixos").get(0).path("noMes").path("situacao").asString()).isEqualTo("CONTA");
        assertThat(ok(PAINEL, ana).path("despesas").asString()).isEqualTo("950.00");
    }

    @Test
    void adicionarDuasVezesNaoDuplicaERemoverApagaSoOsExemplos() {
        var ana = novaPessoa();
        long mercado = despesa(ana, "Mercado", 1, "VARIAVEL");
        lancar(ana, "2027-03-05", mercado, forma(ana, "Pix"), "10");
        var reais = linhas(ana, false);
        adicionar(ana);
        var exemplos = linhas(ana, true);
        assertThat(exemplos).allSatisfy(n -> assertThat(n).isPositive());

        adicionar(ana);
        assertThat(linhas(ana, true)).isEqualTo(exemplos);

        assertThat(delete(EXEMPLOS, ana).status()).isEqualTo(204);
        assertThat(linhas(ana, true)).containsOnly(0L);
        assertThat(linhas(ana, false)).isEqualTo(reais);
        assertThat(ok(PAINEL, ana).path("temExemplos").asBoolean()).isFalse();
        assertThat(delete(EXEMPLOS, ana).status()).isEqualTo(204);

        adicionar(ana);
        assertThat(linhas(ana, true)).isEqualTo(exemplos);
    }

    @Test
    void exemploNaoSeEditaNemSeUsaEmRegistroReal() {
        var ana = novaPessoa();
        adicionar(ana);
        long categoria = ok(CATEGORIAS, ana).valueStream().filter(c -> c.path("nome").asString().equals("Mercado (exemplo)"))
                .findFirst().orElseThrow().path("id").asLong();
        long forma = primeiro(FORMAS, ana);
        long minha = despesa(ana, "Contas", 1, "FIXA");
        long pix = forma(ana, "Pix");

        var lancamento = ok(LANCAMENTOS, ana).path("lancamentos").get(0).path("id").asLong();
        var fixo = ok(FIXOS, ana).path("fixos").get(0).path("id").asLong();
        var parcelamento = primeiro(PARCELAMENTOS, ana);

        var corpoCategoria = Map.of("nome", "Outra", "tipo", "DESPESA", "natureza", "FIXA");
        assertThat(put(CATEGORIAS + "/" + categoria, ana, corpoCategoria).status()).isEqualTo(409);
        assertThat(put(FORMAS + "/" + forma, ana, Map.of("nome", "Outra")).status()).isEqualTo(409);
        assertThat(patch(CATEGORIAS + "/" + categoria + "/situacao", ana, Map.of("ativa", false)).status())
                .isEqualTo(409);
        assertThat(patch(FORMAS + "/" + forma + "/situacao", ana, Map.of("ativa", false)).status()).isEqualTo(409);
        assertThat(put(LANCAMENTOS + "/" + lancamento, ana, dados("2027-03-01", minha, pix, "1")).status())
                .isEqualTo(409);
        assertThat(put(FIXOS + "/" + fixo, ana, fixo("X", minha, pix, "1", 1, "2027-03", null)).status())
                .isEqualTo(409);
        assertThat(put(PARCELAMENTOS + "/" + parcelamento, ana, contrato("X", minha, pix, "1", 2, "2027-03-01", 0))
                .status()).isEqualTo(409);
        for (String caminho : new String[] {CATEGORIAS + "/" + categoria, FORMAS + "/" + forma,
            LANCAMENTOS + "/" + lancamento, FIXOS + "/" + fixo, PARCELAMENTOS + "/" + parcelamento}) {
            var r = delete(caminho, ana);
            assertThat(r.status()).as(caminho).isEqualTo(409);
            assertThat(r.mensagem()).contains("exemplo");
        }

        var comCategoria = post(LANCAMENTOS, ana, dados("2027-03-01", categoria, pix, "1"));
        assertThat(comCategoria.status()).isEqualTo(400);
        assertThat(comCategoria.campo("categoriaId")).contains("exemplo");
        var comForma = post(LANCAMENTOS, ana, dados("2027-03-01", minha, forma, "1"));
        assertThat(comForma.campo("formaPagamentoId")).contains("exemplo");
        assertThat(post(FIXOS, ana, fixo("X", categoria, pix, "1", 1, "2027-03", null)).status()).isEqualTo(400);
        assertThat(post(PARCELAMENTOS, ana, contrato("X", minha, forma, "1", 2, "2027-03-01", 0)).status())
                .isEqualTo(400);
        assertThat(put(METAS, ana, meta(categoria, "2027-03", "1")).status()).isEqualTo(400);
    }

    @Test
    void semAutenticacaoDa401EMetodoErradoNaoFazNada() {
        assertThat(post(EXEMPLOS, null, Map.of()).status()).isEqualTo(401);
        assertThat(delete(EXEMPLOS, null).status()).isEqualTo(401);
        var ana = novaPessoa();
        assertThat(chamar(HttpMethod.PUT, EXEMPLOS, ana.token(), "{}").status()).isEqualTo(405);
        assertThat(linhas(ana, true)).containsOnly(0L);
    }

    @Test
    void outroUsuarioNaoVeNemApagaEAExclusaoDaContaLevaOsExemplos() {
        var ana = novaPessoa();
        var bruno = novaPessoa();
        adicionar(ana);
        var daAna = linhas(ana, true);

        assertThat(delete(EXEMPLOS, bruno).status()).isEqualTo(204);
        assertThat(linhas(ana, true)).isEqualTo(daAna);
        assertThat(ok(CATEGORIAS, bruno).size()).isZero();
        assertThat(ok(PAINEL, bruno).path("temExemplos").asBoolean()).isFalse();
        assertThat(delete(CATEGORIAS + "/" + primeiro(CATEGORIAS, ana), bruno).status()).isEqualTo(404);

        var r = chamar(HttpMethod.DELETE, "/api/v1/auth/conta", ana.token(),
                json.writeValueAsString(Map.of("senha", SENHA)));
        assertThat(r.status()).isEqualTo(204);
        assertThat(linhas(ana, true)).containsOnly(0L);
    }
}
