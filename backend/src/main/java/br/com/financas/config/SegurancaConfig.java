package br.com.financas.config;

import br.com.financas.auth.UsuarioRepository;
import br.com.financas.comum.ErroResposta;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class SegurancaConfig {

    private static final Set<String> CAMINHOS_PUBLICOS = Set.of(
            "/api/v1/auth/cadastro",
            "/api/v1/auth/entrar",
            "/api/v1/auth/recuperar-senha",
            "/api/v1/auth/redefinir-senha");

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, UsuarioRepository usuarios, JsonMapper json) throws Exception {
        AuthenticationEntryPoint naoAutenticado = (pedido, resposta, erro) -> {
            resposta.setStatus(HttpStatus.UNAUTHORIZED.value());
            resposta.setHeader("WWW-Authenticate", "Bearer");
            resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
            resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
            resposta.getWriter().write(json.writeValueAsString(
                    ErroResposta.de("Sua sessão não é válida. Entre de novo.")));
        };

        // Nas rotas públicas um token velho é ignorado, para não impedir o usuário de entrar.
        DefaultBearerTokenResolver padrao = new DefaultBearerTokenResolver();

        return http
                // a API não usa cookie: o token vai no cabeçalho, então não há o que o CSRF proteger
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(CAMINHOS_PUBLICOS.toArray(String[]::new)).permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint(naoAutenticado))
                .oauth2ResourceServer(o -> o
                        .authenticationEntryPoint(naoAutenticado)
                        .bearerTokenResolver((HttpServletRequest pedido) ->
                                CAMINHOS_PUBLICOS.contains(pedido.getServletPath()) ? null : padrao.resolve(pedido))
                        .jwt(j -> j.jwtAuthenticationConverter(autenticacao(usuarios))))
                .build();
    }

    /** O principal é o id do usuário. Conta excluída ou senha trocada invalidam o token. */
    private Converter<Jwt, AbstractAuthenticationToken> autenticacao(UsuarioRepository usuarios) {
        return jwt -> {
            Long id;
            try {
                id = Long.valueOf(jwt.getSubject());
            } catch (NumberFormatException e) {
                throw new InvalidBearerTokenException("Token sem usuário");
            }
            Object versao = jwt.getClaim("ver");
            boolean valido = versao instanceof Number numero
                    && usuarios.existsByIdAndVersaoToken(id, numero.intValue());
            if (!valido) {
                throw new InvalidBearerTokenException("Token revogado");
            }
            return UsernamePasswordAuthenticationToken.authenticated(id, jwt, List.of());
        };
    }

    @Bean
    SecretKey chaveJwt(AppPropriedades propriedades) {
        String segredo = propriedades.jwt().segredo();
        byte[] bytes = segredo == null ? new byte[0] : segredo.getBytes(StandardCharsets.UTF_8);
        if (segredo == null || segredo.isBlank() || bytes.length < 32) {
            throw new IllegalStateException(
                    "Defina a variável de ambiente APP_JWT_SEGREDO com pelo menos 32 caracteres. Veja o README.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder codificadorJwt(SecretKey chaveJwt) {
        return NimbusJwtEncoder.withSecretKey(chaveJwt).build();
    }

    @Bean
    JwtDecoder decodificadorJwt(SecretKey chaveJwt, Clock relogio) {
        NimbusJwtDecoder decodificador = NimbusJwtDecoder.withSecretKey(chaveJwt)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        JwtTimestampValidator validade = new JwtTimestampValidator(Duration.ZERO);
        validade.setClock(relogio);
        validade.setAllowEmptyExpiryClaim(false);
        decodificador.setJwtValidator(validade);
        return decodificador;
    }

    @Bean
    PasswordEncoder codificadorDeSenha() {
        return new BCryptPasswordEncoder();
    }
}
