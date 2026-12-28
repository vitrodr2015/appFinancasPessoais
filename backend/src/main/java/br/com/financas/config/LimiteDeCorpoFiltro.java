package br.com.financas.config;

import br.com.financas.comum.ErroResposta;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/** Nenhum cadastro precisa de um corpo grande; recusa antes de ocupar memória. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LimiteDeCorpoFiltro extends OncePerRequestFilter {

    static final int LIMITE = 64 * 1024;

    private final JsonMapper json;

    public LimiteDeCorpoFiltro(JsonMapper json) {
        this.json = json;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest pedido, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        if (pedido.getContentLengthLong() > LIMITE) {
            recusar(resposta);
            return;
        }
        byte[] corpo = pedido.getInputStream().readNBytes(LIMITE + 1);
        if (corpo.length > LIMITE) {
            recusar(resposta);
            return;
        }
        cadeia.doFilter(comCorpo(pedido, corpo), resposta);
    }

    private void recusar(HttpServletResponse resposta) throws IOException {
        resposta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resposta.getWriter().write(json.writeValueAsString(
                ErroResposta.de("Os dados enviados são grandes demais. Encurte os textos e tente de novo.")));
    }

    private static HttpServletRequest comCorpo(HttpServletRequest pedido, byte[] corpo) {
        ByteArrayInputStream bytes = new ByteArrayInputStream(corpo);
        ServletInputStream fluxo = new ServletInputStream() {
            @Override
            public int read() {
                return bytes.read();
            }

            @Override
            public int read(byte[] destino, int inicio, int tamanho) {
                return bytes.read(destino, inicio, tamanho);
            }

            @Override
            public boolean isFinished() {
                return bytes.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(ReadListener ouvinte) {
                throw new UnsupportedOperationException();
            }
        };
        return new HttpServletRequestWrapper(pedido) {
            @Override
            public ServletInputStream getInputStream() {
                return fluxo;
            }
        };
    }
}
