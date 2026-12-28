package br.com.financas.auth;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.financas.apoio.TesteDeIntegracao;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** ACE-01, ACE-02 e RT02. */
class AutenticacaoTest extends TesteDeIntegracao {

    private static final String CADASTRO = "/api/v1/auth/cadastro";
    private static final String ENTRAR = "/api/v1/auth/entrar";

    private Map<String, String> conta(String nome, String email, String senha) {
        return Map.of("nome", nome, "email", email, "senha", senha);
    }

    @Test
    void criaContaGravandoSoOHashEDepoisEntra() {
        String email = emailNovo();
        var criada = post(CADASTRO, null, conta("  Ana  ", "  " + email.toUpperCase() + " ", SENHA));
        assertThat(criada.status()).isEqualTo(201);
        assertThat(criada.corpo().path("usuario").path("nome").asString()).isEqualTo("Ana");
        assertThat(criada.corpo().path("usuario").path("email").asString()).isEqualTo(email);
        assertThat(criada.texto()).doesNotContain(SENHA).doesNotContain("senha").doesNotContain("$2a$");

        String hash = jdbc.queryForObject("SELECT senha_hash FROM usuario WHERE email = ?", String.class, email);
        assertThat(hash).startsWith("$2a$").doesNotContain(SENHA);

        var entrada = post(ENTRAR, null, Map.of("email", email.toUpperCase(), "senha", SENHA));
        assertThat(entrada.status()).isEqualTo(200);
        assertThat(entrada.corpo().path("expiraEm").asString()).startsWith("2027-03-10T23:00");
        var eu = chamar(HttpMethod.GET, "/api/v1/auth/eu", entrada.corpo().path("token").asString(), null);
        assertThat(eu.status()).isEqualTo(200);
        assertThat(eu.corpo().path("email").asString()).isEqualTo(email);
    }

    @Test
    void recusaEmailRepetido() {
        var ana = novaPessoa();
        var r = post(CADASTRO, null, conta("Outra", " " + ana.email().toUpperCase(), SENHA));
        assertThat(r.status()).isEqualTo(409);
        assertThat(r.campo("email")).contains("Já existe uma conta");
    }

    @Test
    void cadastroInvalidoApontaCadaCampo() {
        var r = post(CADASTRO, null, conta("   ", "sem-formato", "curta"));
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.campo("nome")).isEqualTo("Informe o nome.");
        assertThat(r.campo("email")).contains("nome@exemplo.com");
        assertThat(r.campo("senha")).contains("8 caracteres");

        var vazio = post(CADASTRO, null, "{}");
        assertThat(vazio.status()).isEqualTo(400);
        assertThat(vazio.corpo().path("campos").size()).isEqualTo(3);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"''", "{\"nome\":", "null", "[]", "isto não é json", "{}x"})
    void corpoIlegivelDa400(String corpo) {
        var r = post(CADASTRO, null, corpo);
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.mensagem()).isNotBlank();
    }

    @Test
    void textosLongosDao400() {
        var senha73 = post(CADASTRO, null, conta("Ana", emailNovo(), "a".repeat(73)));
        assertThat(senha73.status()).isEqualTo(400);
        assertThat(senha73.campo("senha")).contains("longa demais");
        // 37 letras acentuadas ocupam 74 bytes
        assertThat(post(CADASTRO, null, conta("Ana", emailNovo(), "é".repeat(37))).status()).isEqualTo(400);
        assertThat(post(CADASTRO, null, conta("Ana", emailNovo(), "a".repeat(72))).status()).isEqualTo(201);
        assertThat(post(ENTRAR, null, Map.of("email", emailNovo(), "senha", "a".repeat(200))).status())
                .isEqualTo(400);

        assertThat(post(CADASTRO, null, conta("n".repeat(1000), emailNovo(), SENHA)).campo("nome"))
                .contains("100");
        assertThat(post(CADASTRO, null, conta("Ana", "a".repeat(300) + "@x.com", SENHA)).status()).isEqualTo(400);
        var enorme = post(CADASTRO, null, conta("n".repeat(200_000), emailNovo(), SENHA));
        assertThat(enorme.status()).isEqualTo(400);
        assertThat(enorme.mensagem()).contains("grandes demais");
    }

    @Test
    void senhaErradaEEmailInexistenteDaoAMesmaResposta() {
        var ana = novaPessoa();
        var errada = post(ENTRAR, null, Map.of("email", ana.email(), "senha", "outra-senha"));
        var inexistente = post(ENTRAR, null, Map.of("email", emailNovo(), "senha", "outra-senha"));
        assertThat(errada.status()).isEqualTo(401);
        assertThat(inexistente.status()).isEqualTo(401);
        assertThat(errada.texto()).isEqualTo(inexistente.texto());
    }

    @Test
    void tokenVelhoNaoImpedeDeEntrar() {
        var ana = novaPessoa();
        var r = chamar(HttpMethod.POST, ENTRAR, "token-estragado",
                json.writeValueAsString(Map.of("email", ana.email(), "senha", SENHA)));
        assertThat(r.status()).isEqualTo(200);
    }

    @ParameterizedTest
    @CsvSource({
        "GET,/api/v1/auth/eu", "DELETE,/api/v1/auth/conta",
        "GET,/api/v1/categorias", "POST,/api/v1/categorias", "GET,/api/v1/categorias/1",
        "PUT,/api/v1/categorias/1", "PATCH,/api/v1/categorias/1/situacao", "DELETE,/api/v1/categorias/1",
        "GET,/api/v1/formas-pagamento", "POST,/api/v1/formas-pagamento", "GET,/api/v1/formas-pagamento/1",
        "PUT,/api/v1/formas-pagamento/1", "PATCH,/api/v1/formas-pagamento/1/situacao",
        "DELETE,/api/v1/formas-pagamento/1",
        "GET,/api/v1/configuracoes", "PUT,/api/v1/configuracoes"
    })
    void rotaProtegidaExigeTokenValido(String metodo, String caminho) {
        var ana = novaPessoa();
        String[] partes = ana.token().split("\\.");
        Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();
        String dadosDeOutro = b64.encodeToString(
                "{\"sub\":\"1\",\"ver\":0,\"exp\":9999999999}".getBytes(StandardCharsets.UTF_8));
        String semAssinatura = b64.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8))
                + "." + partes[1] + ".";

        for (String token : new String[] {
                null,
                "qualquer-coisa",
                partes[0] + "." + dadosDeOutro + "." + partes[2],
                semAssinatura,
                assinar("outra-chave-com-pelo-menos-32-bytes-de-tamanho", ana.id())}) {
            var r = chamar(HttpMethod.valueOf(metodo), caminho, token, "{}");
            assertThat(r.status()).as("token %s", token).isEqualTo(401);
            assertThat(r.mensagem()).contains("Entre de novo");
        }
    }

    @Test
    void tokenExpiradoDa401() {
        var ana = novaPessoa();
        relogio.adiantar(Duration.ofHours(8).minusSeconds(1));
        assertThat(get("/api/v1/auth/eu", ana).status()).isEqualTo(200);
        relogio.adiantar(Duration.ofSeconds(2));
        assertThat(get("/api/v1/auth/eu", ana).status()).isEqualTo(401);
    }

    @Test
    void tokenSemExpiracaoDa401() {
        var ana = novaPessoa();
        var semExp = JwtClaimsSet.builder().subject(String.valueOf(ana.id())).claim("ver", 0).build();
        String token = codificador(SEGREDO)
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), semExp))
                .getTokenValue();
        assertThat(chamar(HttpMethod.GET, "/api/v1/auth/eu", token, null).status()).isEqualTo(401);
    }

    @Test
    void errosDeProtocoloNaoViram500() {
        var ana = novaPessoa();
        assertThat(get("/api/v1/nao-existe", ana).status()).isEqualTo(404);
        assertThat(delete("/api/v1/categorias", ana).status()).isEqualTo(405);
        assertThat(get("/api/v1/categorias/abc", ana).status()).isEqualTo(400);
        assertThat(get("/api/v1/categorias/99999999999999999999", ana).status()).isEqualTo(400);
        assertThat(List.of(get("/api/v1/nao-existe", ana).mensagem())).allMatch(m -> !m.isBlank());
    }

    private static NimbusJwtEncoder codificador(String segredo) {
        return NimbusJwtEncoder.withSecretKey(new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .build();
    }

    private String assinar(String segredo, long usuarioId) {
        var dados = JwtClaimsSet.builder().subject(String.valueOf(usuarioId)).claim("ver", 0)
                .issuedAt(relogio.instant()).expiresAt(relogio.instant().plusSeconds(3600)).build();
        return codificador(segredo)
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), dados))
                .getTokenValue();
    }
}
