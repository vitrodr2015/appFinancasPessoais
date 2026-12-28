package br.com.financas.formapagamento;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeIntegracao;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;

/** CAD-03, RT03 e CAD-08 para cartões. */
class CartaoTest extends TesteDeIntegracao {

    private static final String URL = "/api/v1/formas-pagamento";

    private static Map<String, Object> cartao(String nome, Object fechamento, Object vencimento) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", nome);
        m.put("cartao", true);
        m.put("diaFechamento", fechamento);
        m.put("diaVencimento", vencimento);
        return m;
    }

    private long criar(Pessoa p, Object corpo) {
        var r = post(URL, p, corpo);
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }

    private long cartoesNoBanco(Pessoa p) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM forma_pagamento WHERE usuario_id = ? AND cartao",
                Long.class, p.id());
    }

    @Test
    void criaConsultaEEdita() {
        var ana = novaPessoa();
        long id = criar(ana, cartao("Azul", 1, 31));
        var lido = get(URL + "/" + id, ana).corpo();
        assertThat(lido.path("cartao").asBoolean()).isTrue();
        assertThat(lido.path("diaFechamento").asInt()).isEqualTo(1);
        assertThat(lido.path("diaVencimento").asInt()).isEqualTo(31);

        var editado = put(URL + "/" + id, ana, cartao("Azul", 28, 5));
        assertThat(editado.status()).as(editado.texto()).isEqualTo(200);
        assertThat(editado.corpo().path("diaFechamento").asInt()).isEqualTo(28);

        // sem o campo "cartao", nada do cartão muda por acidente
        var renomeado = put(URL + "/" + id, ana, Map.of("nome", "Roxo")).corpo();
        assertThat(renomeado.path("cartao").asBoolean()).isTrue();
        assertThat(renomeado.path("diaVencimento").asInt()).isEqualTo(5);

        var comum = put(URL + "/" + id, ana, Map.of("nome", "Roxo", "cartao", false)).corpo();
        assertThat(comum.path("cartao").asBoolean()).isFalse();
        assertThat(comum.path("diaFechamento").isNull()).isTrue();
        assertThat(comum.path("diaVencimento").isNull()).isTrue();
    }

    @Test
    void cartaoExigeOsDoisDiasDe1a31() {
        var ana = novaPessoa();
        var sem = post(URL, ana, Map.of("nome", "Azul", "cartao", true));
        assertThat(sem.status()).isEqualTo(400);
        assertThat(sem.campo("diaFechamento")).contains("de 1 a 31");
        assertThat(sem.campo("diaVencimento")).contains("de 1 a 31");
        for (Object dia : new Object[] {0, 32, -1, 1000}) {
            assertThat(post(URL, ana, cartao("Azul", dia, 10)).campo("diaFechamento")).contains("de 1 a 31");
            assertThat(post(URL, ana, cartao("Azul", 10, dia)).campo("diaVencimento")).contains("de 1 a 31");
        }
        for (Object dia : new Object[] {"dez", "5", 5.5, 99999999999L, true}) {
            var r = post(URL, ana, cartao("Azul", dia, 10));
            assertThat(r.status()).as(String.valueOf(dia)).isEqualTo(400);
            assertThat(r.campo("diaFechamento")).isNotEmpty();
        }
        long id = criar(ana, Map.of("nome", "Pix"));
        assertThat(put(URL + "/" + id, ana, cartao("Pix", null, 10)).status()).isEqualTo(400);
        assertThat(get(URL + "/" + id, ana).corpo().path("cartao").asBoolean()).isFalse();
        assertThat(cartoesNoBanco(ana)).isZero();
    }

    @Test
    void formaComumIgnoraOsDias() {
        var ana = novaPessoa();
        var r = post(URL, ana, Map.of("nome", "Pix", "diaFechamento", 5, "diaVencimento", 40));
        assertThat(r.status()).isEqualTo(201);
        assertThat(r.corpo().path("cartao").asBoolean()).isFalse();
        assertThat(r.corpo().path("diaFechamento").isNull()).isTrue();
        assertThat(r.corpo().path("diaVencimento").isNull()).isTrue();
    }

    @Test
    void noMaximoCincoContandoOsDesativados() {
        var ana = novaPessoa();
        List<Long> ids = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            ids.add(criar(ana, cartao("Cartão " + i, 5, 12)));
        }
        patch(URL + "/" + ids.getFirst() + "/situacao", ana, Map.of("ativa", false));

        var sexto = post(URL, ana, cartao("Cartão 6", 5, 12));
        assertThat(sexto.status()).isEqualTo(409);
        assertThat(sexto.campo("cartao")).contains("5 cartões");

        long comum = criar(ana, Map.of("nome", "Pix"));
        assertThat(put(URL + "/" + comum, ana, cartao("Pix", 5, 12)).status()).isEqualTo(409);
        assertThat(cartoesNoBanco(ana)).isEqualTo(5);
        // o limite não impede editar um dos cinco
        assertThat(put(URL + "/" + ids.get(1), ana, cartao("Cartão 2", 6, 13)).status()).isEqualTo(200);
        // o limite é de cada usuário
        var bruno = novaPessoa();
        for (int i = 1; i <= 5; i++) {
            criar(bruno, cartao("Cartão " + i, 5, 12));
        }
        // excluir um sem uso libera a vaga
        assertThat(delete(URL + "/" + ids.get(2), ana).status()).isEqualTo(204);
        assertThat(put(URL + "/" + comum, ana, cartao("Pix", 5, 12)).status()).isEqualTo(200);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void criacoesAoMesmoTempoNaoPassamDoLimite(boolean transformandoFormasComuns) throws Exception {
        var ana = novaPessoa();
        for (int i = 1; i <= 4; i++) {
            criar(ana, cartao("Cartão " + i, 5, 12));
        }
        int juntos = 8;
        List<Long> comuns = new ArrayList<>();
        for (int i = 0; transformandoFormasComuns && i < juntos; i++) {
            comuns.add(criar(ana, Map.of("nome", "Comum " + i)));
        }
        var largada = new CyclicBarrier(juntos);
        try (var fila = Executors.newFixedThreadPool(juntos)) {
            var pedidos = new ArrayList<java.util.concurrent.Callable<Integer>>();
            for (int i = 0; i < juntos; i++) {
                int n = i;
                pedidos.add(() -> {
                    largada.await();
                    var corpo = cartao("Extra " + n, 5, 12);
                    var r = transformandoFormasComuns
                            ? put(URL + "/" + comuns.get(n), ana, corpo)
                            : post(URL, ana, corpo);
                    // a recusa tem de ser a do limite, não um erro qualquer do banco
                    if (r.status() == 409) {
                        assertThat(r.campo("cartao")).contains("5 cartões");
                    }
                    return r.status();
                });
            }
            List<Integer> status = new ArrayList<>();
            for (var f : fila.invokeAll(pedidos)) {
                status.add(f.get());
            }
            assertThat(status).containsOnlyOnce(transformandoFormasComuns ? 200 : 201)
                    .filteredOn(s -> s == 409).hasSize(juntos - 1);
        }
        assertThat(cartoesNoBanco(ana)).isEqualTo(5);
    }

    @Test
    void semAutenticacaoEOutroUsuario() {
        var ana = novaPessoa();
        var bruno = novaPessoa();
        long id = criar(ana, cartao("Azul", 5, 12));
        assertThat(chamar(HttpMethod.GET, URL + "/" + id, null, null).status()).isEqualTo(401);
        assertThat(post(URL, null, cartao("X", 5, 12)).status()).isEqualTo(401);
        assertThat(put(URL + "/" + id, null, cartao("X", 5, 12)).status()).isEqualTo(401);
        assertThat(get(URL + "/" + id, bruno).status()).isEqualTo(404);
        assertThat(put(URL + "/" + id, bruno, cartao("Invadido", 1, 2)).status()).isEqualTo(404);
        assertThat(get(URL + "/" + id, ana).corpo().path("diaFechamento").asInt()).isEqualTo(5);
        assertThat(cartoesNoBanco(bruno)).isZero();
    }
}
