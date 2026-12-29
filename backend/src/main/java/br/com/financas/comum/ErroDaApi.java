package br.com.financas.comum;

import java.util.Map;
import org.springframework.http.HttpStatus;

public class ErroDaApi extends RuntimeException {

    private final HttpStatus status;
    private final Map<String, String> campos;

    public ErroDaApi(HttpStatus status, String mensagem, Map<String, String> campos) {
        super(mensagem);
        this.status = status;
        this.campos = campos;
    }

    public static ErroDaApi naoEncontrado() {
        return new ErroDaApi(HttpStatus.NOT_FOUND, "Registro não encontrado.", Map.of());
    }

    public static ErroDaApi conflito(String mensagem) {
        return new ErroDaApi(HttpStatus.CONFLICT, mensagem, Map.of());
    }

    public static ErroDaApi conflitoNoCampo(String campo, String mensagem) {
        return new ErroDaApi(HttpStatus.CONFLICT, mensagem, Map.of(campo, mensagem));
    }

    public static ErroDaApi campoInvalido(String campo, String mensagem) {
        return new ErroDaApi(HttpStatus.BAD_REQUEST, mensagem, Map.of(campo, mensagem));
    }

    public static ErroDaApi invalido(String mensagem) {
        return new ErroDaApi(HttpStatus.BAD_REQUEST, mensagem, Map.of());
    }

    /** RN14: exemplo não se edita; sai de uma vez, junto dos outros. */
    public static ErroDaApi registroDeExemplo() {
        return conflito("Este é um registro de exemplo e não pode ser alterado. "
                + "Para apagar todos os exemplos, use \"Remover exemplos\" na Visão geral.");
    }

    public HttpStatus status() {
        return status;
    }

    public Map<String, String> campos() {
        return campos;
    }
}
