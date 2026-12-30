package br.com.financas.conferencia;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeMetas;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** CON-01 a CON-05, com RN12 e RN13 pela API. */
class ConferenciaTest extends TesteDeMetas {

    private JsonNode conferencia(Pessoa p, String mes) {
        return ok(CONFERENCIA + "?mes=" + mes, p);
    }

    private static String mensagem(JsonNode conferencia) {
        return conferencia.path("fechamento").path("mensagem").asString().replace('\u00a0', ' ');
    }

    @Test
    void dizSeRendaReservaEMetasFecham() {
        var b = base();
        var p = b.pessoa();
        salvarPlano(p, plano("5000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "500", "0", 6));
        var fecha = conferencia(p, "2027-03").path("fechamento");
        assertThat(fecha.path("situacao").asString()).isEqualTo("FECHA");
        assertThat(fecha.path("renda").asString()).isEqualTo("5000.00");
        assertThat(fecha.path("aporte").asString()).isEqualTo("500.00");
        assertThat(fecha.path("metas").asString()).isEqualTo("4500.00");
        assertThat(fecha.path("diferenca").asString()).isEqualTo("0.00");

        put(METAS, p, meta(b.contas(), "2027-03", "4600"));
        var passa = conferencia(p, "2027-03");
        assertThat(passa.path("fechamento").path("situacao").asString()).isEqualTo("PASSA");
        assertThat(passa.path("fechamento").path("diferenca").asString()).isEqualTo("-100.00");
        assertThat(mensagem(passa)).contains("R$ 100,00", "R$ 5.000,00", "R$ 500,00", "R$ 4.600,00");

        put(METAS, p, meta(b.contas(), "2027-03", "4000.01"));
        var sobra = conferencia(p, "2027-03");
        assertThat(sobra.path("fechamento").path("situacao").asString()).isEqualTo("SOBRA");
        assertThat(sobra.path("fechamento").path("diferenca").asString()).isEqualTo("499.99");
        assertThat(mensagem(sobra)).contains("R$ 499,99", "sem destino", "editada");

        // o valor a guardar maior que a renda
        salvarPlano(p, plano("100", "VALOR_FIXO", "RESERVA_PRIMEIRO", "500", "0", 6));
        delete(METAS + "?categoriaId=" + b.contas() + "&mes=2027-03", p);
        var alto = conferencia(p, "2027-03");
        assertThat(alto.path("fechamento").path("diferenca").asString()).isEqualTo("-400.00");
        assertThat(mensagem(alto)).contains("valor a guardar é maior que a renda");
    }

    @Test
    void semCategoriaComPesoARendaFicaSemDestino() {
        var p = novaPessoa();
        salvarPlano(p, plano("100", "VALOR_FIXO", "RESERVA_PRIMEIRO", "0", "0", 6));
        var r = conferencia(p, "2027-03");
        assertThat(r.path("categorias").size()).isZero();
        assertThat(mensagem(r)).contains("R$ 100,00", "peso acima de zero");
    }

    @Test
    void comparaMetaMediaRealizadoEEstadoPorCategoria() {
        var b = base();
        var p = b.pessoa();
        long azul = cartao(p, "Azul", 5, 12);
        long lazer = despesa(p, "Lazer", 0, "VARIAVEL");
        salvarPlano(p, plano("1000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "0", "0", 6));
        // janeiro e fevereiro têm despesa; dezembro não
        lancarComo(p, "Jan", "2027-01-10", b.contas(), b.pix(), "100");
        lancarComo(p, "Fev", "2027-02-10", lazer, b.pix(), "200.01");
        // março: lançamento, fixo, parcela e compra no cartão de fevereiro
        lancarComo(p, "Mar", "2027-03-01", b.contas(), b.pix(), "51");
        lancarComo(p, "No cartão", "2027-02-20", b.contas(), azul, "300");
        criar(FIXOS, p, fixo("Água", b.contas(), b.pix(), "400", 10, "2027-03", null));
        criar(PARCELAMENTOS, p, contrato("Sofá", b.contas(), b.pix(), "100", 2, "2027-03-20", 0));
        // abril não entra em março
        lancarComo(p, "Abr", "2027-04-01", b.contas(), b.pix(), "999");

        var marco = conferencia(p, "2027-03");
        var contas = da(marco, b.contas());
        assertThat(contas.path("meta").asString()).isEqualTo("1000.00");
        assertThat(contas.path("media").asString()).isEqualTo("50.00");
        assertThat(contas.path("realizado").asString()).isEqualTo("851.00");
        assertThat(contas.path("percentual").asString()).isEqualTo("85.1");
        assertThat(contas.path("estado").asString()).isEqualTo("ATENCAO");
        assertThat(contas.path("parcelas").asString()).isEqualTo("100.00");
        assertThat(contas.path("livre").asString()).isEqualTo("900.00");
        var semMeta = da(marco, lazer);
        assertThat(semMeta.path("media").asString()).isEqualTo("100.01");
        assertThat(semMeta.path("estado").asString()).isEqualTo("SEM_META");
        assertThat(semMeta.path("percentual").isNull()).isTrue();

        // o limite configurado muda o estado
        put("/api/v1/configuracoes", p, Map.of("limiteAtencao", 90, "anoInicial", 2027));
        assertThat(da(conferencia(p, "2027-03"), b.contas()).path("estado").asString()).isEqualTo("DENTRO");

        // parcela maior que a meta deixa o livre negativo
        put(METAS, p, meta(b.contas(), "2027-03", "40"));
        var apertado = da(conferencia(p, "2027-03"), b.contas());
        assertThat(apertado.path("livre").asString()).isEqualTo("-60.00");
        assertThat(apertado.path("estado").asString()).isEqualTo("ESTOUROU");
    }

    @Test
    void categoriaDesativadaApareceComGastoOuMetaEditada() {
        var b = base();
        var p = b.pessoa();
        long gasta = despesa(p, "Gasta", 1, "VARIAVEL");
        long editada = despesa(p, "Editada", 1, "VARIAVEL");
        long parada = despesa(p, "Parada", 1, "VARIAVEL");
        lancarComo(p, "x", "2027-03-01", gasta, b.pix(), "5");
        put(METAS, p, meta(editada, "2027-03", "7"));
        for (long id : new long[] {gasta, editada, parada}) {
            patch(CATEGORIAS + "/" + id + "/situacao", p, Map.of("ativa", false));
        }
        var r = conferencia(p, "2027-03");
        assertThat(textos(r.path("categorias"), "categoria")).containsExactly("Contas", "Editada", "Gasta");
        assertThat(da(r, gasta).path("estado").asString()).isEqualTo("ESTOUROU");
    }

    @Test
    void reservaSomaGuardarERetirarAteOMes() {
        var b = base();
        var p = b.pessoa();
        long guardar = categoria(p, "Guardei", "GUARDAR");
        long retirar = categoria(p, "Saque", "RETIRAR");
        long azul = cartao(p, "Azul", 5, 12);
        salvarPlano(p, plano("5000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "1000", "2000", 6));
        lancarComo(p, "g", "2026-05-01", guardar, b.pix(), "900");
        lancarComo(p, "r", "2027-02-28", retirar, b.pix(), "100");
        lancarComo(p, "g", "2027-04-30", guardar, b.pix(), "200");
        // conta na fatura de maio
        lancarComo(p, "g", "2027-04-06", guardar, azul, "50");
        for (String mes : new String[] {"2027-01", "2027-02", "2027-03"}) {
            lancarComo(p, "d", mes + "-15", b.contas(), b.pix(), "3000");
        }
        // abril não entra na média de abril
        lancarComo(p, "d", "2027-04-15", b.contas(), b.pix(), "99999");

        var reserva = conferencia(p, "2027-04").path("reserva");
        assertThat(reserva.path("media").asString()).isEqualTo("3000.00");
        assertThat(reserva.path("mesesDesejados").asInt()).isEqualTo(6);
        assertThat(reserva.path("meta").asString()).isEqualTo("18000.00");
        assertThat(reserva.path("guardado").asString()).isEqualTo("3000.00");
        assertThat(reserva.path("falta").asString()).isEqualTo("15000.00");
        assertThat(reserva.path("mesesParaCompletar").asInt()).isEqualTo(15);
        assertThat(reserva.path("previsao").asString()).isEqualTo("2028-07");
        assertThat(reserva.path("cobertura").asString()).isEqualTo("1.0");
        assertThat(conferencia(p, "2027-05").path("reserva").path("guardado").asString()).isEqualTo("3050.00");
    }

    @Test
    void semDespesaAnteriorEAporteZeroNaoHaPrevisao() {
        var b = base();
        var p = b.pessoa();
        var vazia = conferencia(p, "2027-03").path("reserva");
        for (String campo : new String[] {"media", "meta", "falta", "mesesParaCompletar", "previsao", "cobertura"}) {
            assertThat(vazia.path(campo).isNull()).as(campo).isTrue();
        }
        assertThat(vazia.path("guardado").asString()).isEqualTo("0.00");

        lancarComo(p, "d", "2027-02-15", b.contas(), b.pix(), "100");
        var semAporte = conferencia(p, "2027-03").path("reserva");
        assertThat(semAporte.path("falta").asString()).isEqualTo("600.00");
        assertThat(semAporte.path("mesesParaCompletar").isNull()).isTrue();
        assertThat(semAporte.path("previsao").isNull()).isTrue();
    }

    @Test
    void separaFixosEVariaveisPelaNaturezaSoNasDespesas() {
        var b = base();
        var p = b.pessoa();
        long casa = despesa(p, "Casa", 3, "FIXA");
        salvarPlano(p, plano("1000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "0", "0", 6));
        lancarComo(p, "a", "2027-03-01", casa, b.pix(), "800");
        lancarComo(p, "b", "2027-03-01", b.contas(), b.pix(), "100");
        lancarComo(p, "salário", "2027-03-01", b.salario(), b.pix(), "5000");

        var natureza = conferencia(p, "2027-03").path("natureza");
        assertThat(textos(natureza, "natureza")).containsExactly("FIXA", "VARIAVEL");
        assertThat(textos(natureza, "meta")).containsExactly("750.00", "250.00");
        assertThat(textos(natureza, "realizado")).containsExactly("800.00", "100.00");
        assertThat(textos(natureza, "diferenca")).containsExactly("-50.00", "150.00");
    }

    @Test
    void mesInvalidoESemAutenticacao() {
        assertThat(get(CONFERENCIA + "?mes=2027-00", novaPessoa()).campo("mes")).isNotBlank();
        assertThat(get(CONFERENCIA, null).status()).isEqualTo(401);
    }

    @Test
    void naoMostraNadaDeOutroUsuario() {
        var b = base();
        var p = b.pessoa();
        salvarPlano(p, plano("5000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "500", "900", 6));
        lancarComo(p, "d", "2027-02-15", b.contas(), b.pix(), "100");
        lancarComo(p, "g", "2027-02-15", categoria(p, "Guardei", "GUARDAR"), b.pix(), "100");

        var r = conferencia(novaPessoa(), "2027-03");
        assertThat(r.path("categorias").size()).isZero();
        assertThat(r.path("fechamento").path("renda").asString()).isEqualTo("0.00");
        assertThat(r.path("reserva").path("guardado").asString()).isEqualTo("0.00");
        assertThat(r.path("reserva").path("media").isNull()).isTrue();
    }

    /** VIS-17: o comprimento da barra de cada meta vem pronto. */
    @Test
    void barraDeCadaMetaVaiDeZeroACemEParaNoCheio() {
        var b = base();
        var p = b.pessoa();
        long lazer = despesa(p, "Lazer", 0, "VARIAVEL");
        salvarPlano(p, plano("1000", "VALOR_FIXO", "RESERVA_PRIMEIRO", "0", "0", 6));
        lancarComo(p, "Mar", "2027-03-01", b.contas(), b.pix(), "851");

        var marco = conferencia(p, "2027-03");
        assertThat(da(marco, b.contas()).path("barra").asString()).isEqualTo("85.1");
        assertThat(da(marco, lazer).path("barra").asString()).isEqualTo("0.0");

        // meta zero com gasto e gasto acima da meta enchem a barra
        lancarComo(p, "Jogo", "2027-03-02", lazer, b.pix(), "1");
        put(METAS, p, meta(b.contas(), "2027-03", "40"));
        var estourado = conferencia(p, "2027-03");
        assertThat(da(estourado, lazer).path("barra").asString()).isEqualTo("100.0");
        assertThat(da(estourado, b.contas()).path("barra").asString()).isEqualTo("100.0");
    }
}
