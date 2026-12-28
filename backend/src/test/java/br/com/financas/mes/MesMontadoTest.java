package br.com.financas.mes;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteComFixosEParcelas;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** LAN-06, VIS-09, PAR-03, RN04, RN05, RN06 e RN08 com o mês montado. Hoje é 10/03/2027. */
class MesMontadoTest extends TesteComFixosEParcelas {

    private JsonNode painel(Pessoa p, String mes) {
        var r = get(PAINEL + "?mes=" + mes, p);
        assertThat(r.status()).as(r.texto()).isEqualTo(200);
        return r.corpo();
    }

    @Test
    void lancamentoTrocaFixoEParcelaSemDuplicar() {
        var b = base();
        criar(FIXOS, b.pessoa(), fixo("Água", b.contas(), b.pix(), "150", 10, "2027-01", null));
        criar(PARCELAMENTOS, b.pessoa(),
                contrato("Celular", b.contas(), b.pix(), "200", 12, "2026-09-15", 6));
        assertThat(painel(b.pessoa(), "2027-03").path("despesas").asString()).isEqualTo("350.00");

        lancarComo(b.pessoa(), "agua", "2027-03-02", b.contas(), b.pix(), "172");
        lancarComo(b.pessoa(), "celular  7/12", "2027-03-03", b.contas(), b.pix(), "210");
        lancarComo(b.pessoa(), "Celular 6/12", "2027-04-03", b.contas(), b.pix(), "1");

        var marco = painel(b.pessoa(), "2027-03");
        assertThat(marco.path("despesas").asString()).isEqualTo("382.00");
        assertThat(marco.path("automaticos").size()).isZero();
        assertThat(marco.path("quantidade").asInt()).isEqualTo(2);
        var abril = painel(b.pessoa(), "2027-04");
        assertThat(abril.path("despesas").asString()).isEqualTo("351.00");
        assertThat(textos(abril.path("automaticos"), "descricao")).containsExactly("Água", "Celular 8/12");
        // o lançamento no lugar da parcela não a marca como paga
        assertThat(marco.path("divida").path("saldo").asString()).isEqualTo("1200.00");

        // A08: sem o lançamento, o fixo volta a contar
        long id = get(LANCAMENTOS + "?mes=2027-03", b.pessoa()).corpo().path("lancamentos").valueStream()
                .filter(l -> l.path("descricao").asString().equals("agua")).findFirst().orElseThrow()
                .path("id").asLong();
        delete(LANCAMENTOS + "/" + id, b.pessoa());
        assertThat(painel(b.pessoa(), "2027-03").path("despesas").asString()).isEqualTo("360.00");
    }

    @Test
    void fixosEParcelasEntramEmTotaisFaturasEListaDoMes() {
        var b = base();
        long azul = cartao(b.pessoa(), "Azul", 5, 12);
        criar(FIXOS, b.pessoa(), fixo("Salário", b.salario(), b.pix(), "5000", 5, "2027-01", null));
        criar(FIXOS, b.pessoa(), fixo("Internet", b.contas(), azul, "100", 10, "2027-01", null));
        criar(PARCELAMENTOS, b.pessoa(), contrato("Sofá", b.contas(), azul, "300", 3, "2027-02-20", 0));
        lancarComo(b.pessoa(), "Feira", "2027-03-01", b.contas(), b.pix(), "50.10");

        var marco = painel(b.pessoa(), "2027-03");
        assertThat(marco.path("receitas").asString()).isEqualTo("5000.00");
        assertThat(marco.path("despesas").asString()).isEqualTo("450.10");
        assertThat(marco.path("saldo").asString()).isEqualTo("4549.90");
        assertThat(marco.path("faturas").get(0).path("total").asString()).isEqualTo("400.00");
        assertThat(textos(marco.path("recentes"), "descricao")).containsExactly("Feira");
        var automaticos = marco.path("automaticos");
        assertThat(textos(automaticos, "descricao")).containsExactly("Internet", "Salário", "Sofá 1/3");
        var internet = automaticos.get(0);
        assertThat(internet.path("origem").asString()).isEqualTo("FIXO");
        assertThat(internet.path("data").asString()).isEqualTo("2027-02-10");
        assertThat(internet.path("faturaVenceEm").asString()).isEqualTo("2027-03-12");
        assertThat(internet.path("contaEm").asString()).isEqualTo("2027-03");
        var sofa = automaticos.get(2);
        assertThat(sofa.path("origem").asString()).isEqualTo("PARCELA");
        assertThat(sofa.path("data").asString()).isEqualTo("2027-03-12");
        assertThat(sofa.path("atrasada").asBoolean()).isFalse();

        var lista = get(LANCAMENTOS + "?mes=2027-03", b.pessoa()).corpo();
        assertThat(textos(lista.path("lancamentos"), "descricao")).containsExactly("Feira");
        assertThat(textos(lista.path("automaticos"), "descricao")).containsExactly("Internet", "Salário", "Sofá 1/3");
        assertThat(textos(lista.path("porCategoria"), "total")).containsExactly("450.10", "5000.00");
        assertThat(textos(lista.path("porFormaPagamento"), "despesas")).containsExactly("400.00", "50.10");
        assertThat(lista.path("porFormaPagamento").get(0).path("cartao").asBoolean()).isTrue();
    }

    @Test
    void cartaoDesativadoApareceNoMesEmQueTemParcela() {
        var b = base();
        long azul = cartao(b.pessoa(), "Azul", 5, 12);
        criar(PARCELAMENTOS, b.pessoa(), contrato("Sofá", b.contas(), azul, "300", 1, "2027-02-20", 0));
        patch(FORMAS + "/" + azul + "/situacao", b.pessoa(), Map.of("ativa", false));
        assertThat(painel(b.pessoa(), "2027-03").path("faturas").size()).isEqualTo(1);
        assertThat(painel(b.pessoa(), "2027-04").path("faturas").size()).isZero();
    }

    @Test
    void parcelaAtrasadaFicaNoMesDoVencimento() {
        var b = base();
        criar(PARCELAMENTOS, b.pessoa(), contrato("Curso", b.contas(), b.pix(), "80", 2, "2027-02-01", 0));
        var fevereiro = painel(b.pessoa(), "2027-02").path("automaticos");
        assertThat(textos(fevereiro, "descricao")).containsExactly("Curso 1/2");
        assertThat(fevereiro.get(0).path("atrasada").asBoolean()).isTrue();
        assertThat(textos(painel(b.pessoa(), "2027-03").path("automaticos"), "descricao"))
                .containsExactly("Curso 2/2");
        assertThat(painel(b.pessoa(), "2027-04").path("automaticos").size()).isZero();
    }

    @Test
    void dividaSomaSaldoQuitacaoEOsProximos12Meses() {
        var b = base();
        var vazia = painel(b.pessoa(), "2027-03").path("divida");
        assertThat(vazia.path("contratos").asInt()).isZero();
        assertThat(vazia.path("saldo").asString()).isEqualTo("0.00");
        assertThat(vazia.path("quitacao").isNull()).isTrue();

        criar(PARCELAMENTOS, b.pessoa(), contrato("Carro", b.contas(), b.pix(), "1000.50", 24, "2027-01-20", 1));
        criar(PARCELAMENTOS, b.pessoa(), contrato("Curso", b.contas(), b.pix(), "80", 3, "2027-03-01", 1));
        criar(PARCELAMENTOS, b.pessoa(), contrato("Quitado", b.contas(), b.pix(), "7", 60, "2027-03-01", 60));

        // a dívida é a partir de hoje, mesmo consultando outro mês
        var divida = painel(b.pessoa(), "2028-06").path("divida");
        assertThat(divida.path("contratos").asInt()).isEqualTo(3);
        assertThat(divida.path("parcelasRestantes").asInt()).isEqualTo(25);
        assertThat(divida.path("atrasadas").asInt()).isEqualTo(1);
        assertThat(divida.path("saldo").asString()).isEqualTo("23171.50");
        assertThat(divida.path("quitacao").asString()).isEqualTo("2028-12-20");
        var meses = divida.path("meses");
        assertThat(meses.size()).isEqualTo(12);
        assertThat(meses.get(0).path("mes").asString()).isEqualTo("2027-03");
        // em março a 1/3 do curso já está paga
        assertThat(textos(meses, "total")).startsWith("1000.50", "1080.50", "1080.50", "1000.50");
        assertThat(meses.get(11).path("mes").asString()).isEqualTo("2028-02");
    }

    @Test
    void viradaDeAnoNaDivida() {
        var b = base();
        criar(PARCELAMENTOS, b.pessoa(), contrato("Curso", b.contas(), b.pix(), "80", 3, "2027-12-31", 0));
        relogio.fixar(Instant.parse("2027-12-31T15:00:00Z"));
        var token = post("/api/v1/auth/entrar", null, Map.of("email", b.pessoa().email(), "senha", SENHA))
                .corpo().path("token").asString();
        var p = new Pessoa(b.pessoa().id(), b.pessoa().email(), token);
        var meses = painel(p, "2027-12").path("divida").path("meses");
        assertThat(textos(meses, "mes")).startsWith("2027-12", "2028-01", "2028-02", "2028-03");
        assertThat(textos(meses, "total")).startsWith("80.00", "80.00", "80.00", "0.00");
    }
}
