package br.com.financas.config;

import java.time.Duration;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppPropriedades(Jwt jwt, Recuperacao recuperacao, String urlDoSite, String remetente, ZoneId fuso) {

    public record Jwt(String segredo, Duration validade) {
    }

    public record Recuperacao(Duration validade) {
    }
}
