package br.com.financas.comum;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;

@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);
    private static final String CORRIJA = "Corrija os campos indicados.";

    @ExceptionHandler(ErroDaApi.class)
    ResponseEntity<ErroResposta> erroDaApi(ErroDaApi erro) {
        return ResponseEntity.status(erro.status()).body(new ErroResposta(erro.getMessage(), erro.campos()));
    }

    /** Rede de segurança: os serviços tratam os casos esperados com mensagem própria. */
    @ExceptionHandler({DataIntegrityViolationException.class, PessimisticLockingFailureException.class})
    ResponseEntity<ErroResposta> conflitoNoBanco(Exception erro) {
        LOG.warn("Conflito no banco: {}", erro.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErroResposta.de("Os dados mudaram enquanto você salvava. Atualize a tela e tente de novo."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErroResposta> inesperado(Exception erro) {
        LOG.error("Erro inesperado", erro);
        return ResponseEntity.internalServerError()
                .body(ErroResposta.de("Algo deu errado no servidor. Tente de novo em instantes."));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException erro,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest pedido) {
        Map<String, String> campos = new LinkedHashMap<>();
        // "obrigatório" tem prioridade sobre as demais mensagens do mesmo campo
        erro.getBindingResult().getFieldErrors().stream()
                .filter(TratadorDeErros::ehObrigatorio)
                .forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        erro.getBindingResult().getFieldErrors()
                .forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ErroResposta(CORRIJA, campos));
    }

    private static boolean ehObrigatorio(FieldError erro) {
        return "NotBlank".equals(erro.getCode()) || "NotNull".equals(erro.getCode());
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException erro,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest pedido) {
        String campo = campoComErro(erro.getCause());
        ErroResposta corpo = campo == null
                ? ErroResposta.de("Não foi possível ler os dados enviados. Envie um JSON válido.")
                : new ErroResposta(CORRIJA, Map.of(campo, "Valor em formato inválido. Confira o que foi digitado."));
        return ResponseEntity.badRequest().body(corpo);
    }

    private static String campoComErro(Throwable causa) {
        if (causa instanceof DatabindException || causa instanceof JacksonException) {
            var caminho = ((JacksonException) causa).getPath();
            if (!caminho.isEmpty()) {
                return caminho.getFirst().getPropertyName();
            }
        }
        return null;
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception erro, Object corpo, HttpHeaders cabecalhos,
            HttpStatusCode status, WebRequest pedido) {
        String mensagem = switch (status.value()) {
            case 404 -> "Endereço não encontrado.";
            case 405 -> "Operação não permitida neste endereço.";
            case 415 -> "Envie os dados como application/json.";
            default -> status.is4xxClientError()
                    ? "Requisição inválida. Confira os dados enviados."
                    : "Algo deu errado no servidor. Tente de novo em instantes.";
        };
        return ResponseEntity.status(status).headers(cabecalhos).body(ErroResposta.de(mensagem));
    }
}
