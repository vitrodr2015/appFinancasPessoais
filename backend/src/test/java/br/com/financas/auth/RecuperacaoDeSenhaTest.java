package br.com.financas.auth;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeIntegracao;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** ACE-04. */
class RecuperacaoDeSenhaTest extends TesteDeIntegracao {

    private static final String PEDIR = "/api/v1/auth/recuperar-senha";
    private static final String REDEFINIR = "/api/v1/auth/redefinir-senha";
    private static final Pattern LINK = Pattern.compile("http://site\\.teste/redefinir-senha#codigo=([\\w-]+)");

    private String pedirCodigo(String email) {
        assertThat(post(PEDIR, null, Map.of("email", email)).status()).isEqualTo(202);
        var achado = LINK.matcher(emailsPara(email).getFirst());
        assertThat(achado.find()).isTrue();
        return achado.group(1);
    }

    private int redefinir(String codigo, String senha) {
        return post(REDEFINIR, null, Map.of("codigo", codigo, "novaSenha", senha)).status();
    }

    private int entrar(String email, String senha) {
        return post("/api/v1/auth/entrar", null, Map.of("email", email, "senha", senha)).status();
    }

    @Test
    void respondeIgualExistindoOuNaoOEmail() {
        var ana = novaPessoa();
        String ninguem = emailNovo();
        var existe = post(PEDIR, null, Map.of("email", "  " + ana.email().toUpperCase()));
        var naoExiste = post(PEDIR, null, Map.of("email", ninguem));
        assertThat(existe.status()).isEqualTo(202);
        assertThat(naoExiste.status()).isEqualTo(202);
        assertThat(existe.texto()).isEqualTo(naoExiste.texto());
        assertThat(emailsPara(ana.email())).hasSize(1);
        assertThat(emailsPara(ninguem)).isEmpty();
    }

    @Test
    void emailInvalidoDa400() {
        assertThat(post(PEDIR, null, Map.of("email", "x")).campo("email")).contains("nome@exemplo.com");
        assertThat(post(PEDIR, null, "{}").campo("email")).isEqualTo("Informe o e-mail.");
    }

    @Test
    void trocaASenhaUmaVezEDerrubaOsTokensAntigos() {
        var ana = novaPessoa();
        String codigo = pedirCodigo(ana.email());

        String gravado = jdbc.queryForObject("SELECT hash FROM token_recuperacao WHERE usuario_id = ?",
                String.class, ana.id());
        assertThat(gravado).hasSize(64).isNotEqualTo(codigo);

        assertThat(redefinir(codigo, "senha-nova-456")).isEqualTo(204);
        assertThat(entrar(ana.email(), "senha-nova-456")).isEqualTo(200);
        assertThat(entrar(ana.email(), SENHA)).isEqualTo(401);
        assertThat(get("/api/v1/categorias", ana).status()).isEqualTo(401);
        assertThat(redefinir(codigo, "senha-nova-789")).isEqualTo(400);
    }

    @Test
    void codigoInventadoOuVencidoERecusado() {
        var ana = novaPessoa();
        var inventado = post(REDEFINIR, null, Map.of("codigo", "inventado", "novaSenha", "senha-nova-456"));
        assertThat(inventado.status()).isEqualTo(400);
        assertThat(inventado.mensagem()).contains("Peça um novo");

        String codigo = pedirCodigo(ana.email());
        relogio.adiantar(Duration.ofHours(1).plusSeconds(1));
        assertThat(redefinir(codigo, "senha-nova-456")).isEqualTo(400);
        assertThat(entrar(ana.email(), SENHA)).isEqualTo(200);
    }

    @Test
    void pedidoNovoInvalidaOAnterior() {
        var ana = novaPessoa();
        String antigo = pedirCodigo(ana.email());
        String novo = pedirCodigo(ana.email());
        assertThat(novo).isNotEqualTo(antigo);
        assertThat(redefinir(antigo, "senha-nova-456")).isEqualTo(400);
        assertThat(redefinir(novo, "senha-nova-456")).isEqualTo(204);
    }

    @Test
    void senhaNovaInvalidaNaoGastaOLink() {
        var ana = novaPessoa();
        String codigo = pedirCodigo(ana.email());
        assertThat(redefinir(codigo, "curta")).isEqualTo(400);
        assertThat(redefinir(codigo, "a".repeat(73))).isEqualTo(400);
        assertThat(redefinir(codigo, "senha-nova-456")).isEqualTo(204);
    }
}
