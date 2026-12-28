package br.com.financas.auth;

import br.com.financas.comum.ErroDaApi;
import br.com.financas.config.AppPropriedades;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ACE-04: link de uso único, com prazo; no banco fica só o hash do código. */
@Service
public class RecuperacaoSenhaService {

    private static final Logger LOG = LoggerFactory.getLogger(RecuperacaoSenhaService.class);
    private static final String LINK_INVALIDO = "Este link não vale mais. Peça um novo e-mail de recuperação.";

    private final UsuarioRepository usuarios;
    private final TokenRecuperacaoRepository tokens;
    private final PasswordEncoder senhas;
    private final JavaMailSender correio;
    private final AppPropriedades propriedades;
    private final Clock relogio;
    private final SecureRandom sorteio = new SecureRandom();

    RecuperacaoSenhaService(UsuarioRepository usuarios, TokenRecuperacaoRepository tokens, PasswordEncoder senhas,
            JavaMailSender correio, AppPropriedades propriedades, Clock relogio) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.senhas = senhas;
        this.correio = correio;
        this.propriedades = propriedades;
        this.relogio = relogio;
    }

    /**
     * Roda fora da requisição: a resposta e o tempo dela são iguais, exista o e-mail ou não.
     */
    @Async("filaDeEmail")
    public void pedir(String email) {
        usuarios.findByEmail(email).ifPresent(usuario -> {
            byte[] bytes = new byte[32];
            sorteio.nextBytes(bytes);
            String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            tokens.substituir(usuario.getId(), hash(codigo),
                    relogio.instant().plus(propriedades.recuperacao().validade()));
            enviar(usuario, codigo);
        });
    }

    @Transactional
    public void redefinir(String codigo, String novaSenha) {
        String hash = hash(codigo);
        Long usuarioId = tokens.donoDoCodigoValido(hash, relogio.instant()).stream().findFirst()
                .orElseThrow(() -> ErroDaApi.invalido(LINK_INVALIDO));
        Usuario usuario = usuarios.travar(usuarioId).orElseThrow(() -> ErroDaApi.invalido(LINK_INVALIDO));
        if (!tokens.consumir(usuarioId, hash)) {
            throw ErroDaApi.invalido(LINK_INVALIDO);
        }
        usuario.trocarSenha(senhas.encode(novaSenha));
    }

    private void enviar(Usuario usuario, String codigo) {
        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(propriedades.remetente());
        mensagem.setTo(usuario.getEmail());
        mensagem.setSubject("Crie uma nova senha");
        // o código vai depois do "#", que o navegador não envia a servidores
        mensagem.setText("""
                Olá, %s.

                Recebemos um pedido para trocar a sua senha. Para criar uma nova, abra este endereço:

                %s/redefinir-senha#codigo=%s

                O link funciona uma vez só e expira em %d minutos.
                Se não foi você, ignore este e-mail: sua senha continua a mesma.
                """.formatted(usuario.getNome(), propriedades.urlDoSite().replaceAll("/+$", ""), codigo,
                propriedades.recuperacao().validade().toMinutes()));
        try {
            correio.send(mensagem);
        } catch (RuntimeException e) {
            LOG.error("Não foi possível enviar o e-mail de recuperação. Confira as variáveis SMTP_*.", e);
        }
    }

    static String hash(String codigo) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
