package br.com.financas.comum;

import java.util.Map;

/** Formato único de erro da API: uma mensagem geral e, quando houver, uma por campo. */
public record ErroResposta(String mensagem, Map<String, String> campos) {

    public static ErroResposta de(String mensagem) {
        return new ErroResposta(mensagem, Map.of());
    }
}
