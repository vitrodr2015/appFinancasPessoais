package br.com.financas.fixo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteComFixosEParcelas;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.JsonNode;

/** FIX-01 a FIX-03, RN02 a RN04, RT03, CAD-08. */
class FixoTest extends TesteComFixosEParcelas {

    private JsonNode noMes(Pessoa p, String mes) {
        var r = get(FIXOS + "?mes=" + mes, p);
        assertThat(r.status()).as(r.texto()).isEqualTo(200);
        return r.corpo().path("fixos").get(0).path("noMes");
    }

    @Test
    void criaListaConsultaEditaEExclui() {
        var b = base();
        var criado = post(FIXOS, b.pessoa(), fixo("  Água   da casa ", b.contas(), b.pix(), "150", 10, "2027-01", ""));
        assertThat(criado.status()).as(criado.texto()).isEqualTo(201);
        long id = criado.corpo().path("id").asLong();

        var lido = get(FIXOS + "/" + id, b.pessoa()).corpo();
        assertThat(lido.path("nome").asString()).isEqualTo("Água da casa");
        assertThat(lido.path("categoria").asString()).isEqualTo("Contas");
        assertThat(lido.path("formaPagamento").asString()).isEqualTo("Pix");
        assertThat(lido.path("tipo").asString()).isEqualTo("DESPESA");
        assertThat(lido.path("valor").asString()).isEqualTo("150.00");
        assertThat(lido.path("dia").asInt()).isEqualTo(10);
        assertThat(lido.path("inicio").asString()).isEqualTo("2027-01");
        assertThat(lido.path("fim").isNull()).isTrue();
        assertThat(lido.has("usuarioId")).isFalse();

        var editado = put(FIXOS + "/" + id, b.pessoa(),
                fixo("Salário", b.salario(), b.pix(), "5000.00", 5, "2027-02", "2027-12"));
        assertThat(editado.status()).as(editado.texto()).isEqualTo(200);
        assertThat(editado.corpo().path("tipo").asString()).isEqualTo("RECEITA");
        assertThat(editado.corpo().path("fim").asString()).isEqualTo("2027-12");

        assertThat(delete(FIXOS + "/" + id, b.pessoa()).status()).isEqualTo(204);
        assertThat(get(FIXOS, b.pessoa()).corpo().path("fixos").size()).isZero();
        assertThat(delete(FIXOS + "/" + id, b.pessoa()).status()).isEqualTo(404);
    }

    @Test
    void situacaoNoMesSegueRN03eRN04() {
        var b = base();
        criar(FIXOS, b.pessoa(), fixo("Água", b.contas(), b.pix(), "150", 31, "2027-02", "2028-02"));
        lancarComo(b.pessoa(), "agua", "2027-03-02", b.contas(), b.pix(), "172");

        assertThat(noMes(b.pessoa(), "2027-01").path("situacao").asString()).isEqualTo("FORA_DO_PERIODO");
        assertThat(noMes(b.pessoa(), "2027-01").path("data").isNull()).isTrue();
        assertThat(noMes(b.pessoa(), "2027-02").path("data").asString()).isEqualTo("2027-02-28");
        assertThat(noMes(b.pessoa(), "2027-02").path("situacao").asString()).isEqualTo("CONTA");
        assertThat(noMes(b.pessoa(), "2027-03").path("situacao").asString()).isEqualTo("TROCADO");
        assertThat(noMes(b.pessoa(), "2027-04").path("data").asString()).isEqualTo("2027-04-30");
        assertThat(noMes(b.pessoa(), "2028-02").path("data").asString()).isEqualTo("2028-02-29");
        assertThat(noMes(b.pessoa(), "2028-03").path("situacao").asString()).isEqualTo("FORA_DO_PERIODO");
        // sem o parâmetro, vale o mês atual do servidor
        assertThat(get(FIXOS, b.pessoa()).corpo().path("mes").asString()).isEqualTo("2027-03");
    }

    @Test
    void noCartaoVaiParaAFaturaSeguinteEOLancamentoDoMesDaFaturaATroca() {
        var b = base();
        long azul = cartao(b.pessoa(), "Azul", 5, 12);
        criar(FIXOS, b.pessoa(), fixo("Internet", b.contas(), azul, "100", 10, "2027-03", null));

        var marco = noMes(b.pessoa(), "2027-03");
        assertThat(marco.path("situacao").asString()).isEqualTo("FATURA_SEGUINTE");
        assertThat(marco.path("data").asString()).isEqualTo("2027-03-10");
        assertThat(marco.path("faturaVenceEm").asString()).isEqualTo("2027-04-12");
        assertThat(marco.path("contaEm").asString()).isEqualTo("2027-04");

        // compra feita em março, na fatura de abril
        lancarComo(b.pessoa(), "INTERNET", "2027-03-20", b.contas(), azul, "110");
        assertThat(noMes(b.pessoa(), "2027-03").path("situacao").asString()).isEqualTo("TROCADO");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "-", value = {
        "nome|-", "nome|'   '", "valor|-", "valor|0", "valor|10.005", "valor|abc", "dia|-", "dia|0", "dia|32",
        "dia|abc", "inicio|-", "inicio|''", "inicio|2027-13", "inicio|2027", "inicio|1999-12", "fim|2027-13",
        "fim|2027-02", "categoriaId|-", "categoriaId|999999", "formaPagamentoId|-", "formaPagamentoId|999999"})
    void entradaInvalidaDa400NoCampo(String campo, String valor) {
        var b = base();
        Map<String, Object> corpo = fixo("Água", b.contas(), b.pix(), "150", 10, "2027-03", null);
        corpo.put(campo, valor);
        var r = post(FIXOS, b.pessoa(), corpo);
        assertThat(r.status()).as(r.texto()).isEqualTo(400);
        assertThat(r.campo(campo)).isNotBlank();
        assertThat(get(FIXOS, b.pessoa()).corpo().path("fixos").size()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"GUARDAR", "RETIRAR"})
    void soAceitaReceitaOuDespesa(String tipo) {
        var b = base();
        long reserva = categoria(b.pessoa(), "Reserva", tipo);
        var r = post(FIXOS, b.pessoa(), fixo("Guardar", reserva, b.pix(), "10", 1, "2027-03", null));
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("categoriaId")).contains("Receita ou de Despesa");
    }

    @Test
    void desativadaNaoEntraEmFixoNovoMasOExistenteSegue() {
        var b = base();
        long id = criar(FIXOS, b.pessoa(), fixo("Água", b.contas(), b.pix(), "150", 10, "2027-03", null));
        patch(CATEGORIAS + "/" + b.contas() + "/situacao", b.pessoa(), Map.of("ativa", false));
        patch(FORMAS + "/" + b.pix() + "/situacao", b.pessoa(), Map.of("ativa", false));

        var novo = post(FIXOS, b.pessoa(), fixo("Luz", b.contas(), b.pix(), "90", 10, "2027-03", null));
        assertThat(novo.status()).isEqualTo(400);
        assertThat(novo.campo("categoriaId")).contains("desativada");

        var editado = put(FIXOS + "/" + id, b.pessoa(),
                fixo("Água", b.contas(), b.pix(), "160", 10, "2027-03", null));
        assertThat(editado.status()).as(editado.texto()).isEqualTo(200);
        assertThat(noMes(b.pessoa(), "2027-04").path("situacao").asString()).isEqualTo("CONTA");
    }

    @Test
    void categoriaEFormaUsadasNaoSaemNemMudamDeTipo() {
        var b = base();
        criar(FIXOS, b.pessoa(), fixo("Água", b.contas(), b.pix(), "150", 10, "2027-03", null));
        assertThat(delete(CATEGORIAS + "/" + b.contas(), b.pessoa()).status()).isEqualTo(409);
        assertThat(delete(FORMAS + "/" + b.pix(), b.pessoa()).status()).isEqualTo(409);
        var tipo = put(CATEGORIAS + "/" + b.contas(), b.pessoa(),
                Map.of("nome", "Contas", "tipo", "GUARDAR", "natureza", "FIXA"));
        assertThat(tipo.status()).isEqualTo(409);
    }

    @Test
    void semAutenticacaoDa401() {
        var corpo = fixo("Água", 1, 1, "1", 1, "2027-03", null);
        assertThat(get(FIXOS, null).status()).isEqualTo(401);
        assertThat(get(FIXOS + "/1", null).status()).isEqualTo(401);
        assertThat(post(FIXOS, null, corpo).status()).isEqualTo(401);
        assertThat(put(FIXOS + "/1", null, corpo).status()).isEqualTo(401);
        assertThat(delete(FIXOS + "/1", null).status()).isEqualTo(401);
    }

    @Test
    void naoVeNemMexeNoDeOutroUsuario() {
        var ana = base();
        var bruno = base();
        long id = criar(FIXOS, ana.pessoa(), fixo("Água", ana.contas(), ana.pix(), "150", 10, "2027-03", null));
        var doBruno = fixo("Invadido", bruno.contas(), bruno.pix(), "1", 1, "2027-03", null);

        assertThat(get(FIXOS, bruno.pessoa()).corpo().path("fixos").size()).isZero();
        assertThat(get(FIXOS + "/" + id, bruno.pessoa()).status()).isEqualTo(404);
        assertThat(put(FIXOS + "/" + id, bruno.pessoa(), doBruno).status()).isEqualTo(404);
        assertThat(delete(FIXOS + "/" + id, bruno.pessoa()).status()).isEqualTo(404);
        var comCategoriaAlheia = post(FIXOS, bruno.pessoa(),
                fixo("X", ana.contas(), bruno.pix(), "1", 1, "2027-03", null));
        assertThat(comCategoriaAlheia.campo("categoriaId")).isNotBlank();
        var comFormaAlheia = post(FIXOS, bruno.pessoa(),
                fixo("X", bruno.contas(), ana.pix(), "1", 1, "2027-03", null));
        assertThat(comFormaAlheia.campo("formaPagamentoId")).isNotBlank();
        // o lançamento de um não troca o fixo do outro
        lancarComo(bruno.pessoa(), "Água", "2027-03-02", bruno.contas(), bruno.pix(), "1");
        assertThat(noMes(ana.pessoa(), "2027-03").path("situacao").asString()).isEqualTo("CONTA");
        assertThat(get(FIXOS + "/" + id, ana.pessoa()).corpo().path("valor").asString()).isEqualTo("150.00");
    }
}
