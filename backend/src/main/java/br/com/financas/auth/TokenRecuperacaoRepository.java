package br.com.financas.auth;

import br.com.financas.comum.DadosDoUsuario;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Guarda só o hash do código. A chave é o usuário, então um pedido novo apaga o anterior. */
@Repository
@Order(DadosDoUsuario.CADASTROS)
public class TokenRecuperacaoRepository implements DadosDoUsuario {

    private final JdbcClient jdbc;

    TokenRecuperacaoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void substituir(Long usuarioId, String hash, Instant expiraEm) {
        jdbc.sql("""
                INSERT INTO token_recuperacao (usuario_id, hash, expira_em) VALUES (:usuario, :hash, :expira) AS novo
                ON DUPLICATE KEY UPDATE hash = novo.hash, expira_em = novo.expira_em
                """)
                .param("usuario", usuarioId)
                .param("hash", hash)
                .param("expira", emUtc(expiraEm))
                .update();
    }

    List<Long> donoDoCodigoValido(String hash, Instant agora) {
        return jdbc.sql("SELECT usuario_id FROM token_recuperacao WHERE hash = :hash AND expira_em > :agora")
                .param("hash", hash)
                .param("agora", emUtc(agora))
                .query(Long.class)
                .list();
    }

    /** Devolve false se outro pedido já consumiu o código. */
    boolean consumir(Long usuarioId, String hash) {
        return jdbc.sql("DELETE FROM token_recuperacao WHERE usuario_id = :usuario AND hash = :hash")
                .param("usuario", usuarioId)
                .param("hash", hash)
                .update() == 1;
    }

    @Override
    public void apagarDoUsuario(Long usuarioId) {
        jdbc.sql("DELETE FROM token_recuperacao WHERE usuario_id = :usuario")
                .param("usuario", usuarioId)
                .update();
    }

    private static LocalDateTime emUtc(Instant instante) {
        return LocalDateTime.ofInstant(instante, ZoneOffset.UTC);
    }
}
