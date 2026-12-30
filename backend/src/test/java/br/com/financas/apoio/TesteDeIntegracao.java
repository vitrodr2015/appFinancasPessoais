package br.com.financas.apoio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.mysql.MySQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Aplicação completa sobre MySQL e servidor de e-mail de verdade, em contêineres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TesteDeIntegracao.ComRelogioDeTeste.class)
public abstract class TesteDeIntegracao {

    public static final String SEGREDO = "segredo-usado-somente-nos-testes-automaticos-0001";
    public static final String SENHA = "senha-boa-123";

    protected static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");
    protected static final GenericContainer<?> MAILPIT = new GenericContainer<>("axllent/mailpit:latest")
            .withExposedPorts(1025, 8025)
            .waitingFor(Wait.forHttp("/readyz").forPort(8025));

    static {
        MYSQL.start();
        MAILPIT.start();
    }

    @DynamicPropertySource
    static void propriedades(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registro.add("spring.datasource.username", MYSQL::getUsername);
        registro.add("spring.datasource.password", MYSQL::getPassword);
        registro.add("spring.mail.host", MAILPIT::getHost);
        registro.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));
        registro.add("app.jwt.segredo", () -> SEGREDO);
        registro.add("app.url-do-site", () -> "http://site.teste");
    }

    @TestConfiguration
    static class ComRelogioDeTeste {
        @Bean
        @Primary
        RelogioDeTeste relogioDeTeste() {
            return new RelogioDeTeste();
        }
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected JsonMapper json;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected RelogioDeTeste relogio;
    @Autowired
    private ThreadPoolTaskExecutor filaDeEmail;

    @BeforeEach
    void reiniciarRelogio() {
        relogio.fixar(RelogioDeTeste.INICIO);
    }

    public record Resposta(int status, JsonNode corpo, String texto) {
        public String mensagem() {
            return corpo.path("mensagem").asString();
        }

        public String campo(String nome) {
            return corpo.path("campos").path(nome).asString("");
        }
    }

    public record Pessoa(long id, String email, String token) {
    }

    protected Resposta chamar(HttpMethod metodo, String caminho, String token, String corpo) {
        MockHttpServletRequestBuilder pedido = request(metodo, URI.create(caminho));
        if (token != null) {
            pedido.header("Authorization", "Bearer " + token);
        }
        if (corpo != null) {
            pedido.contentType(MediaType.APPLICATION_JSON).content(corpo.getBytes(StandardCharsets.UTF_8));
        }
        // o MockMvc não preenche o servletPath sozinho, e o filtro de segurança o usa
        pedido.servletPath(URI.create(caminho).getPath());
        try {
            var resposta = mvc.perform(pedido).andReturn().getResponse();
            String texto = resposta.getContentAsString(StandardCharsets.UTF_8);
            JsonNode no = texto.isBlank() ? json.createObjectNode() : json.readTree(texto);
            return new Resposta(resposta.getStatus(), no, texto);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    protected Resposta get(String caminho, Pessoa p) {
        return chamar(HttpMethod.GET, caminho, p == null ? null : p.token(), null);
    }

    protected Resposta post(String caminho, Pessoa p, Object corpo) {
        return chamar(HttpMethod.POST, caminho, p == null ? null : p.token(), texto(corpo));
    }

    protected Resposta put(String caminho, Pessoa p, Object corpo) {
        return chamar(HttpMethod.PUT, caminho, p == null ? null : p.token(), texto(corpo));
    }

    protected Resposta patch(String caminho, Pessoa p, Object corpo) {
        return chamar(HttpMethod.PATCH, caminho, p == null ? null : p.token(), texto(corpo));
    }

    protected Resposta delete(String caminho, Pessoa p) {
        return chamar(HttpMethod.DELETE, caminho, p == null ? null : p.token(), null);
    }

    private String texto(Object corpo) {
        return corpo instanceof String s ? s : json.writeValueAsString(corpo);
    }

    protected static String emailNovo() {
        return "pessoa-" + UUID.randomUUID() + "@exemplo.com";
    }

    /**
     * Conta sem categoria nem forma de pagamento, para o teste montar só o que precisa: as prontas (CAD-09) são
     * apagadas logo depois do cadastro. Para ficar com elas, use {@link #novaContaComProntos()}.
     */
    protected Pessoa novaPessoa() {
        Pessoa p = novaContaComProntos();
        jdbc.update("DELETE FROM categoria WHERE usuario_id = ?", p.id());
        jdbc.update("DELETE FROM forma_pagamento WHERE usuario_id = ?", p.id());
        return p;
    }

    protected Pessoa novaContaComProntos() {
        String email = emailNovo();
        Resposta r = post("/api/v1/auth/cadastro", null,
                java.util.Map.of("nome", "Pessoa de Teste", "email", email, "senha", SENHA));
        assertThat(r.status()).as(r.texto()).isEqualTo(201);
        return new Pessoa(r.corpo().path("usuario").path("id").asLong(), email, r.corpo().path("token").asString());
    }

    /** Espera a fila de e-mail terminar o que já recebeu. */
    protected void esperarEmails() {
        try {
            filaDeEmail.submit(() -> { }).get(20, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    /** Textos dos e-mails que o servidor de teste recebeu para o endereço, do mais novo ao mais antigo. */
    protected List<String> emailsPara(String endereco) {
        esperarEmails();
        String base = "http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(8025) + "/api/v1/";
        String busca = URLEncoder.encode("to:\"" + endereco + "\"", StandardCharsets.UTF_8);
        try (HttpClient http = HttpClient.newHttpClient()) {
            List<String> textos = new ArrayList<>();
            JsonNode lista = baixar(http, base + "search?query=" + busca);
            for (JsonNode mensagem : lista.path("messages")) {
                textos.add(baixar(http, base + "message/" + mensagem.path("ID").asString()).path("Text").asString());
            }
            return textos;
        } catch (IOException | InterruptedException e) {
            throw new AssertionError(e);
        }
    }

    private JsonNode baixar(HttpClient http, String url) throws IOException, InterruptedException {
        return json.readTree(http.send(HttpRequest.newBuilder(URI.create(url)).build(), BodyHandlers.ofString()).body());
    }
}
