package br.com.financas.reserva;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeMetas;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** MET-01 a MET-04: o plano da reserva. */
class PlanoReservaTest extends TesteDeMetas {

    @Test
    void comecaZeradoESalvaOQueForInformado() {
        var ana = novaPessoa();
        var vazio = ok(PLANO, ana);
        assertThat(vazio.path("rendaInformada").asString()).isEqualTo("0.00");
        assertThat(vazio.path("tipoAporte").asString()).isEqualTo("VALOR_FIXO");
        assertThat(vazio.path("modo").asString()).isEqualTo("RESERVA_PRIMEIRO");
        assertThat(vazio.path("aporte").asString()).isEqualTo("0.00");
        assertThat(vazio.path("jaGuardado").asString()).isEqualTo("0.00");
        assertThat(vazio.path("mesesDesejados").asInt()).isEqualTo(6);

        salvarPlano(ana, plano("4500.10", "PERCENTUAL", "CONTAS_PRIMEIRO", "12.5", 1000, 12));
        var salvo = ok(PLANO, ana);
        assertThat(salvo.path("rendaInformada").asString()).isEqualTo("4500.10");
        assertThat(salvo.path("tipoAporte").asString()).isEqualTo("PERCENTUAL");
        assertThat(salvo.path("modo").asString()).isEqualTo("CONTAS_PRIMEIRO");
        assertThat(salvo.path("aporte").asString()).isEqualTo("12.50");
        assertThat(salvo.path("jaGuardado").asString()).isEqualTo("1000.00");
        assertThat(salvo.path("mesesDesejados").asInt()).isEqualTo(12);

        // o segundo envio altera o mesmo plano
        salvarPlano(ana, plano("0", "VALOR_FIXO", "RESERVA_PRIMEIRO", "500", "0", 1));
        assertThat(ok(PLANO, ana).path("aporte").asString()).isEqualTo("500.00");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM plano_reserva WHERE usuario_id = ?", Long.class,
                ana.id())).isEqualTo(1);
    }

    @Test
    void recusaValoresInvalidosComMensagemPorCampo() {
        var ana = novaPessoa();
        var vazio = put(PLANO, ana, Map.of());
        assertThat(vazio.status()).isEqualTo(400);
        for (String campo : new String[] {"rendaInformada", "tipoAporte", "modo", "aporte", "jaGuardado",
            "mesesDesejados"}) {
            assertThat(vazio.campo(campo)).as(campo).isNotBlank();
        }
        var ruim = put(PLANO, ana, plano("-1", "VALOR_FIXO", "RESERVA_PRIMEIRO", "1.005", "abc", 0));
        assertThat(ruim.status()).isEqualTo(400);
        assertThat(ruim.campo("rendaInformada")).contains("negativo");
        assertThat(ruim.campo("aporte")).contains("2 casas");
        assertThat(ruim.campo("jaGuardado")).contains("números");
        assertThat(ruim.campo("mesesDesejados")).contains("1 a 60");
        for (int meses : new int[] {61, 1_000_000}) {
            assertThat(put(PLANO, ana, plano("1", "VALOR_FIXO", "RESERVA_PRIMEIRO", "1", "1", meses))
                    .campo("mesesDesejados")).contains("1 a 60");
        }
        var acima = put(PLANO, ana, plano("1", "PERCENTUAL", "RESERVA_PRIMEIRO", "100.01", "1", 6));
        assertThat(acima.status()).isEqualTo(400);
        assertThat(acima.campo("aporte")).contains("0 a 100");
        // acima de 100 vale como valor fixo
        salvarPlano(ana, plano("1", "VALOR_FIXO", "RESERVA_PRIMEIRO", "100.01", "1", 6));
        salvarPlano(ana, plano("1", "PERCENTUAL", "RESERVA_PRIMEIRO", "100", "1", 6));
        assertThat(put(PLANO, ana, "{\"modo\":\"OUTRO\"}").status()).isEqualTo(400);
    }

    @Test
    void semAutenticacaoDa401() {
        assertThat(get(PLANO, null).status()).isEqualTo(401);
        assertThat(put(PLANO, null, plano("1", "VALOR_FIXO", "RESERVA_PRIMEIRO", "1", "1", 6)).status())
                .isEqualTo(401);
    }

    @Test
    void cadaUmVeSoOProprioPlano() {
        var ana = novaPessoa();
        var bruno = novaPessoa();
        salvarPlano(ana, plano("4500", "VALOR_FIXO", "RESERVA_PRIMEIRO", "500", "900", 6));
        assertThat(ok(PLANO, bruno).path("rendaInformada").asString()).isEqualTo("0.00");
        salvarPlano(bruno, plano("1", "VALOR_FIXO", "RESERVA_PRIMEIRO", "1", "1", 6));
        assertThat(ok(PLANO, ana).path("rendaInformada").asString()).isEqualTo("4500.00");
    }
}
