package br.com.financas.parcelamento;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteComFixosEParcelas;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** PAR-01 e PAR-02, RN02, RN06, RN16, RT03, CAD-08. Hoje é 10/03/2027. */
class ParcelamentoTest extends TesteComFixosEParcelas {

    @Test
    void criaCalculaEditaEExclui() {
        var b = base();
        var criado = post(PARCELAMENTOS, b.pessoa(),
                contrato("Celular", b.contas(), b.pix(), "200", 12, "2026-08-10", 6));
        assertThat(criado.status()).as(criado.texto()).isEqualTo(201);
        long id = criado.corpo().path("id").asLong();

        var lido = get(PARCELAMENTOS + "/" + id, b.pessoa()).corpo();
        assertThat(lido.path("valorParcela").asString()).isEqualTo("200.00");
        assertThat(lido.path("saldo").asString()).isEqualTo("1200.00");
        assertThat(lido.path("restantes").asInt()).isEqualTo(6);
        // 10/08 a 10/02: 7 venceram; a de 10/03 vence hoje
        assertThat(lido.path("vencidas").asInt()).isEqualTo(7);
        assertThat(lido.path("atrasadas").asInt()).isEqualTo(1);
        assertThat(lido.path("quitacao").asString()).isEqualTo("2027-07-10");
        assertThat(lido.path("proxima").path("descricao").asString()).isEqualTo("Celular 7/12");
        assertThat(lido.path("proxima").path("vencimento").asString()).isEqualTo("2027-02-10");
        assertThat(lido.path("proxima").path("atrasada").asBoolean()).isTrue();
        assertThat(lido.path("parcelas").size()).isEqualTo(12);
        assertThat(lido.path("parcelas").get(7).path("atrasada").asBoolean()).isFalse();
        assertThat(lido.has("usuarioId")).isFalse();

        // B09: atualizar as já pagas muda tudo na hora
        var editado = put(PARCELAMENTOS + "/" + id, b.pessoa(),
                contrato("Celular", b.contas(), b.pix(), "200", 12, "2026-08-10", 7));
        assertThat(editado.status()).as(editado.texto()).isEqualTo(200);
        assertThat(editado.corpo().path("saldo").asString()).isEqualTo("1000.00");
        assertThat(editado.corpo().path("atrasadas").asInt()).isZero();
        assertThat(editado.corpo().path("proxima").path("numero").asInt()).isEqualTo(8);

        assertThat(delete(PARCELAMENTOS + "/" + id, b.pessoa()).status()).isEqualTo(204);
        assertThat(get(PARCELAMENTOS, b.pessoa()).corpo().size()).isZero();
        assertThat(delete(PARCELAMENTOS + "/" + id, b.pessoa()).status()).isEqualTo(404);
    }

    @Test
    void noCartaoADataEADaCompraEQuitadoNaoTemProxima() {
        var b = base();
        long azul = cartao(b.pessoa(), "Azul", 5, 12);
        criar(PARCELAMENTOS, b.pessoa(), contrato("Sofá", b.contas(), azul, "100", 2, "2027-03-05", 0));
        criar(PARCELAMENTOS, b.pessoa(), contrato("TV", b.contas(), b.pix(), "100", 60, "2027-03-05", 60));
        var lista = get(PARCELAMENTOS, b.pessoa()).corpo();
        assertThat(textos(lista, "nome")).containsExactly("Sofá", "TV");
        assertThat(textos(lista.get(0).path("parcelas"), "vencimento")).containsExactly("2027-04-12", "2027-05-12");
        assertThat(lista.get(1).path("saldo").asString()).isEqualTo("0.00");
        assertThat(lista.get(1).path("proxima").isNull()).isTrue();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "-", value = {
        "nome|-", "valorParcela|0", "valorParcela|10.005", "valorParcela|-", "quantidade|0", "quantidade|61",
        "quantidade|abc", "quantidade|-", "data|-", "data|2027-02-30", "data|05/03/2027", "jaPagas|-1",
        "jaPagas|4", "jaPagas|-", "categoriaId|-", "formaPagamentoId|999999"})
    void entradaInvalidaDa400NoCampo(String campo, String valor) {
        var b = base();
        Map<String, Object> corpo = contrato("Celular", b.contas(), b.pix(), "200", 3, "2027-03-05", 0);
        corpo.put(campo, valor);
        var r = post(PARCELAMENTOS, b.pessoa(), corpo);
        assertThat(r.status()).as(r.texto()).isEqualTo(400);
        assertThat(r.campo(campo)).isNotBlank();
        assertThat(get(PARCELAMENTOS, b.pessoa()).corpo().size()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"RECEITA", "GUARDAR", "RETIRAR"})
    void soAceitaDespesa(String tipo) {
        var b = base();
        long outra = categoria(b.pessoa(), "Outra", tipo);
        var r = post(PARCELAMENTOS, b.pessoa(), contrato("X", outra, b.pix(), "10", 2, "2027-03-05", 0));
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("categoriaId")).contains("Despesa");
    }

    @Test
    void desativadaECategoriaUsada() {
        var b = base();
        long id = criar(PARCELAMENTOS, b.pessoa(),
                contrato("Celular", b.contas(), b.pix(), "200", 3, "2027-03-05", 0));
        assertThat(delete(CATEGORIAS + "/" + b.contas(), b.pessoa()).status()).isEqualTo(409);
        assertThat(delete(FORMAS + "/" + b.pix(), b.pessoa()).status()).isEqualTo(409);
        assertThat(put(CATEGORIAS + "/" + b.contas(), b.pessoa(),
                Map.of("nome", "Contas", "tipo", "RECEITA", "natureza", "FIXA")).status()).isEqualTo(409);

        patch(FORMAS + "/" + b.pix() + "/situacao", b.pessoa(), Map.of("ativa", false));
        var novo = post(PARCELAMENTOS, b.pessoa(), contrato("TV", b.contas(), b.pix(), "1", 1, "2027-03-05", 0));
        assertThat(novo.campo("formaPagamentoId")).contains("desativada");
        assertThat(put(PARCELAMENTOS + "/" + id, b.pessoa(),
                contrato("Celular", b.contas(), b.pix(), "200", 3, "2027-03-05", 1)).status()).isEqualTo(200);
    }

    @Test
    void semAutenticacaoDa401() {
        var corpo = contrato("X", 1, 1, "1", 1, "2027-03-05", 0);
        assertThat(get(PARCELAMENTOS, null).status()).isEqualTo(401);
        assertThat(get(PARCELAMENTOS + "/1", null).status()).isEqualTo(401);
        assertThat(post(PARCELAMENTOS, null, corpo).status()).isEqualTo(401);
        assertThat(put(PARCELAMENTOS + "/1", null, corpo).status()).isEqualTo(401);
        assertThat(delete(PARCELAMENTOS + "/1", null).status()).isEqualTo(401);
    }

    @Test
    void naoVeNemMexeNoDeOutroUsuario() {
        var ana = base();
        var bruno = base();
        long id = criar(PARCELAMENTOS, ana.pessoa(),
                contrato("Celular", ana.contas(), ana.pix(), "200", 3, "2027-03-05", 0));
        var doBruno = contrato("Invadido", bruno.contas(), bruno.pix(), "1", 1, "2027-03-05", 0);

        assertThat(get(PARCELAMENTOS, bruno.pessoa()).corpo().size()).isZero();
        assertThat(get(PARCELAMENTOS + "/" + id, bruno.pessoa()).status()).isEqualTo(404);
        assertThat(put(PARCELAMENTOS + "/" + id, bruno.pessoa(), doBruno).status()).isEqualTo(404);
        assertThat(delete(PARCELAMENTOS + "/" + id, bruno.pessoa()).status()).isEqualTo(404);
        assertThat(post(PARCELAMENTOS, bruno.pessoa(),
                contrato("X", ana.contas(), bruno.pix(), "1", 1, "2027-03-05", 0)).campo("categoriaId"))
                .isNotBlank();
        assertThat(post(PARCELAMENTOS, bruno.pessoa(),
                contrato("X", bruno.contas(), ana.pix(), "1", 1, "2027-03-05", 0)).campo("formaPagamentoId"))
                .isNotBlank();
        var painel = get(PAINEL + "?mes=2027-03", bruno.pessoa()).corpo();
        assertThat(painel.path("divida").path("saldo").asString()).isEqualTo("0.00");
        assertThat(painel.path("divida").path("contratos").asInt()).isZero();
        assertThat(painel.path("automaticos").size()).isZero();
        assertThat(get(PARCELAMENTOS + "/" + id, ana.pessoa()).corpo().path("nome").asString())
                .isEqualTo("Celular");
    }
}
