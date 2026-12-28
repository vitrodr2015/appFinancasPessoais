package br.com.financas.apoio;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;

/** Atalhos para montar cadastros e lançamentos pela própria API. */
public abstract class TesteComLancamentos extends TesteDeIntegracao {

    protected static final String LANCAMENTOS = "/api/v1/lancamentos";
    protected static final String CATEGORIAS = "/api/v1/categorias";
    protected static final String FORMAS = "/api/v1/formas-pagamento";

    protected long categoria(Pessoa p, String nome, String tipo) {
        var r = post(CATEGORIAS, p, Map.of("nome", nome, "tipo", tipo, "natureza", "VARIAVEL"));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }

    protected long forma(Pessoa p, String nome) {
        var r = post(FORMAS, p, Map.of("nome", nome));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }

    protected static Map<String, Object> dados(String data, long categoria, long forma, Object valor) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("data", data);
        m.put("descricao", "Compra");
        m.put("categoriaId", categoria);
        m.put("formaPagamentoId", forma);
        m.put("valor", valor);
        return m;
    }

    protected long lancar(Pessoa p, String data, long categoria, long forma, String valor) {
        var r = post(LANCAMENTOS, p, dados(data, categoria, forma, valor));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }
}
