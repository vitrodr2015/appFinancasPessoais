package br.com.financas.apoio;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/** Cadastros e corpos de pedido para os testes de fixos, parcelamentos e do mês montado. */
public abstract class TesteComFixosEParcelas extends TesteComLancamentos {

    protected static final String FIXOS = "/api/v1/fixos";
    protected static final String PARCELAMENTOS = "/api/v1/parcelamentos";
    protected static final String PAINEL = "/api/v1/painel";

    protected record Base(Pessoa pessoa, long contas, long salario, long pix) {
    }

    protected Base base() {
        Pessoa p = novaPessoa();
        return new Base(p, categoria(p, "Contas", "DESPESA"), categoria(p, "Renda", "RECEITA"), forma(p, "Pix"));
    }

    protected long cartao(Pessoa p, String nome, int fechamento, int vencimento) {
        var r = post(FORMAS, p, Map.of("nome", nome, "cartao", true, "diaFechamento", fechamento,
                "diaVencimento", vencimento));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }

    protected static Map<String, Object> fixo(String nome, long categoria, long forma, Object valor, int dia,
            String inicio, String fim) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", nome);
        m.put("categoriaId", categoria);
        m.put("formaPagamentoId", forma);
        m.put("valor", valor);
        m.put("dia", dia);
        m.put("inicio", inicio);
        m.put("fim", fim);
        return m;
    }

    protected static Map<String, Object> contrato(String nome, long categoria, long forma, Object valor,
            int quantidade, String data, int jaPagas) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", nome);
        m.put("categoriaId", categoria);
        m.put("formaPagamentoId", forma);
        m.put("valorParcela", valor);
        m.put("quantidade", quantidade);
        m.put("data", data);
        m.put("jaPagas", jaPagas);
        return m;
    }

    protected long criar(String caminho, Pessoa p, Map<String, Object> corpo) {
        var r = post(caminho, p, corpo);
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return r.corpo().path("id").asLong();
    }

    protected void lancarComo(Pessoa p, String descricao, String data, long categoria, long forma, String valor) {
        var corpo = dados(data, categoria, forma, valor);
        corpo.put("descricao", descricao);
        criar(LANCAMENTOS, p, corpo);
    }

    protected static List<String> textos(JsonNode lista, String campo) {
        return lista.valueStream().map(n -> n.path(campo).asString()).toList();
    }
}
