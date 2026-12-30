package br.com.financas.painel;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeMetas;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** VIS-12: o que pede atenção no mês, já filtrado e em ordem. Hoje é 10/03/2027. */
class AtencaoDoPainelTest extends TesteDeMetas {

    private JsonNode atencao(Pessoa p) {
        return ok(PAINEL + "?mes=2027-03", p).path("atencao");
    }

    @Test
    void trazFaturasComValorCategoriasForaDaMetaEParcelasAtrasadas() {
        var ana = novaPessoa();
        long estourada = despesa(ana, "Lazer", 1, "VARIAVEL");
        long emAtencao = despesa(ana, "Mercado", 1, "VARIAVEL");
        long dentro = despesa(ana, "Saúde", 1, "VARIAVEL");
        long pix = forma(ana, "Pix");
        long depois = cartao(ana, "Azul", 1, 20);
        long antes = cartao(ana, "Roxo", 1, 5);
        cartao(ana, "Sem compra", 1, 2);
        for (long categoria : new long[] {estourada, emAtencao, dentro}) {
            assertThat(put(METAS, ana, meta(categoria, "2027-03", "100")).status()).isEqualTo(200);
        }
        lancar(ana, "2027-02-10", estourada, depois, "150");
        lancar(ana, "2027-02-10", emAtencao, antes, "90");
        lancar(ana, "2027-03-02", dentro, pix, "10");
        criar(PARCELAMENTOS, ana, contrato("Sofá", dentro, pix, "20", 5, "2027-01-15", 0));

        JsonNode a = atencao(ana);

        assertThat(textos(a.path("faturas"), "cartao")).containsExactly("Roxo", "Azul");
        assertThat(textos(a.path("faturas"), "total")).containsExactly("90.00", "150.00");
        assertThat(textos(a.path("categorias"), "categoria")).containsExactly("Lazer", "Mercado");
        assertThat(textos(a.path("categorias"), "estado")).containsExactly("ESTOUROU", "ATENCAO");
        assertThat(textos(a.path("categorias"), "realizado")).containsExactly("150.00", "90.00");
        assertThat(textos(a.path("atrasadas"), "descricao")).containsExactly("Sofá 1/5", "Sofá 2/5");
        assertThat(textos(a.path("atrasadas"), "vencimento")).containsExactly("2027-01-15", "2027-02-15");
        assertThat(textos(a.path("atrasadas"), "valor")).containsExactly("20.00", "20.00");
    }

    @Test
    void outroUsuarioNaoVeEContaSemNadaNaoTemAtencao() {
        var ana = novaPessoa();
        long contas = despesa(ana, "Contas", 1, "FIXA");
        long pix = forma(ana, "Pix");
        lancar(ana, "2027-03-02", contas, cartao(ana, "Azul", 1, 5), "10");
        criar(PARCELAMENTOS, ana, contrato("Sofá", contas, pix, "20", 5, "2027-01-15", 0));

        JsonNode a = atencao(novaContaComProntos());

        assertThat(a.path("faturas").size()).isZero();
        assertThat(a.path("categorias").size()).isZero();
        assertThat(a.path("atrasadas").size()).isZero();
        assertThat(get(PAINEL, null).status()).isEqualTo(401);
    }
}
