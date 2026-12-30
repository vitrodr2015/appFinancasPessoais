package br.com.financas.auth;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeIntegracao;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** RT08. */
class ExclusaoDeContaTest extends TesteDeIntegracao {

    private int excluir(Pessoa p, String senha) {
        return chamar(HttpMethod.DELETE, "/api/v1/auth/conta", p.token(),
                json.writeValueAsString(Map.of("senha", senha))).status();
    }

    /** Cria pelo menos uma linha em cada tabela. Tabela nova precisa entrar aqui. */
    private Pessoa pessoaComTudo() {
        Pessoa p = novaPessoa();
        var categoria = post("/api/v1/categorias", p,
                Map.of("nome", "Mercado", "tipo", "DESPESA", "natureza", "VARIAVEL"));
        assertThat(categoria.status()).isEqualTo(201);
        var forma = post("/api/v1/formas-pagamento", p, Map.of("nome", "Pix"));
        assertThat(forma.status()).isEqualTo(201);
        assertThat(post("/api/v1/lancamentos", p, Map.of("data", "2027-03-10", "descricao", "Compra",
                "categoriaId", categoria.corpo().path("id").asLong(),
                "formaPagamentoId", forma.corpo().path("id").asLong(), "valor", "10.00")).status()).isEqualTo(201);
        var cartao = post("/api/v1/formas-pagamento", p,
                Map.of("nome", "Cartão", "cartao", true, "diaFechamento", 5, "diaVencimento", 12));
        assertThat(cartao.status()).isEqualTo(201);
        assertThat(post("/api/v1/lancamentos", p, Map.of("data", "2027-03-10", "descricao", "No cartão",
                "categoriaId", categoria.corpo().path("id").asLong(),
                "formaPagamentoId", cartao.corpo().path("id").asLong(), "valor", "10.00")).status()).isEqualTo(201);
        assertThat(post("/api/v1/fixos", p, Map.of("nome", "Água",
                "categoriaId", categoria.corpo().path("id").asLong(),
                "formaPagamentoId", cartao.corpo().path("id").asLong(), "valor", "10.00", "dia", 10,
                "inicio", "2027-03")).status()).isEqualTo(201);
        assertThat(post("/api/v1/parcelamentos", p, Map.of("nome", "Celular",
                "categoriaId", categoria.corpo().path("id").asLong(),
                "formaPagamentoId", forma.corpo().path("id").asLong(), "valorParcela", "10.00", "quantidade", 3,
                "data", "2027-03-10", "jaPagas", 0)).status()).isEqualTo(201);
        assertThat(put("/api/v1/plano-reserva", p, Map.of("rendaInformada", "1", "tipoAporte", "VALOR_FIXO",
                "modo", "RESERVA_PRIMEIRO", "aporte", "1", "jaGuardado", "1", "mesesDesejados", 6)).status())
                .isEqualTo(200);
        assertThat(put("/api/v1/metas", p, Map.of("categoriaId", categoria.corpo().path("id").asLong(),
                "mes", "2027-03", "valor", "10.00")).status()).isEqualTo(200);
        post("/api/v1/auth/recuperar-senha", null, Map.of("email", p.email()));
        esperarEmails();
        return p;
    }

    private List<String> tabelas() {
        return jdbc.queryForList("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'
                  AND table_name NOT IN ('usuario', 'flyway_schema_history')
                """, String.class);
    }

    private long linhas(String tabela, long usuarioId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + tabela + " WHERE usuario_id = ?", Long.class, usuarioId);
    }

    @Test
    void senhaErradaOuAusenteNaoApagaNada() {
        Pessoa ana = pessoaComTudo();
        assertThat(excluir(ana, "senha-errada")).isEqualTo(400);
        assertThat(excluir(ana, "")).isEqualTo(400);
        assertThat(chamar(HttpMethod.DELETE, "/api/v1/auth/conta", ana.token(), null).status()).isEqualTo(400);
        assertThat(get("/api/v1/categorias", ana).corpo().size()).isEqualTo(1);
    }

    @Test
    void naoSobraNenhumDadoDoUsuarioENadaDosOutrosMuda() {
        Pessoa ana = pessoaComTudo();
        Pessoa bruno = pessoaComTudo();
        for (String tabela : tabelas()) {
            assertThat(linhas(tabela, ana.id()))
                    .as("a tabela %s precisa de usuario_id e de um registro em pessoaComTudo()", tabela)
                    .isPositive();
        }

        assertThat(excluir(ana, SENHA)).isEqualTo(204);

        for (String tabela : tabelas()) {
            assertThat(linhas(tabela, ana.id())).as(tabela).isZero();
            assertThat(linhas(tabela, bruno.id())).as(tabela).isPositive();
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE id = ?", Long.class, ana.id())).isZero();
        assertThat(get("/api/v1/categorias", ana).status()).isEqualTo(401);
        assertThat(post("/api/v1/auth/entrar", null, Map.of("email", ana.email(), "senha", SENHA)).status())
                .isEqualTo(401);

        var nova = post("/api/v1/auth/cadastro", null, Map.of("nome", "Ana", "email", ana.email(), "senha", SENHA));
        assertThat(nova.status()).isEqualTo(201);
        // a conta nova vem só com as 14 prontas (CAD-09): nada da anterior
        var categorias = chamar(HttpMethod.GET, "/api/v1/categorias", nova.corpo().path("token").asString(), null)
                .corpo();
        assertThat(categorias.size()).isEqualTo(14);
        assertThat(categorias.valueStream().map(c -> c.path("nome").asString())).doesNotContain("Mercado");
    }
}
