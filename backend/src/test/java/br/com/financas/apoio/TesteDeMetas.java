package br.com.financas.apoio;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/** Pedidos de plano, metas e conferência. Hoje é 10/03/2027. */
public abstract class TesteDeMetas extends TesteComFixosEParcelas {

    protected static final String PLANO = "/api/v1/plano-reserva";
    protected static final String METAS = "/api/v1/metas";
    protected static final String CONFERENCIA = "/api/v1/conferencia";

    protected static Map<String, Object> plano(Object renda, String tipo, String modo, Object aporte,
            Object jaGuardado, int meses) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rendaInformada", renda);
        m.put("tipoAporte", tipo);
        m.put("modo", modo);
        m.put("aporte", aporte);
        m.put("jaGuardado", jaGuardado);
        m.put("mesesDesejados", meses);
        return m;
    }

    protected void salvarPlano(Pessoa p, Map<String, Object> corpo) {
        var r = put(PLANO, p, corpo);
        assertThat(r.status()).as(r.texto()).isEqualTo(200);
    }

    protected long despesa(Pessoa p, String nome, int peso, String natureza) {
        var r = post(CATEGORIAS, p, Map.of("nome", nome, "tipo", "DESPESA", "natureza", natureza, "peso", peso));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }

    protected static Map<String, Object> meta(long categoria, String mes, Object valor) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("categoriaId", categoria);
        m.put("mes", mes);
        m.put("valor", valor);
        return m;
    }

    protected JsonNode ok(String caminho, Pessoa p) {
        var r = get(caminho, p);
        assertThat(r.status()).as(r.texto()).isEqualTo(200);
        return r.corpo();
    }

    /** A linha da categoria em uma lista de categorias. */
    protected static JsonNode da(JsonNode resposta, long categoria) {
        return resposta.path("categorias").valueStream()
                .filter(c -> c.path("categoriaId").asLong() == categoria)
                .findFirst().orElseThrow(() -> new AssertionError("categoria fora da lista: " + resposta));
    }
}
