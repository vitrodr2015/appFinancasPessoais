package br.com.financas.lancamento;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Aceita o valor como número ou texto do JSON e guarda exatamente o que foi escrito, sem passar por
 * {@code double}. Quem julga o conteúdo é {@link ValorEmDinheiro}.
 */
public class TextoDoValor extends ValueDeserializer<String> {

    @Override
    public String deserialize(JsonParser leitor, DeserializationContext contexto) {
        JsonToken token = leitor.currentToken();
        if (token == JsonToken.VALUE_STRING || token == JsonToken.VALUE_NUMBER_INT
                || token == JsonToken.VALUE_NUMBER_FLOAT) {
            return leitor.getString();
        }
        return (String) contexto.handleUnexpectedToken(contexto.constructType(String.class), leitor);
    }
}
