package br.com.financas.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.ZoneId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** O servidor não pode subir sem um segredo decente para assinar os tokens. */
class SegredoObrigatorioTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "curto", "${APP_JWT_SEGREDO}"})
    void naoSobeSemSegredo(String segredo) {
        var propriedades = new AppPropriedades(new AppPropriedades.Jwt(segredo, Duration.ofHours(1)),
                new AppPropriedades.Recuperacao(Duration.ofHours(1)), "http://x", "a@b.c", ZoneId.of("UTC"));

        assertThatThrownBy(() -> new SegurancaConfig().chaveJwt(propriedades))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_JWT_SEGREDO");
    }
}
