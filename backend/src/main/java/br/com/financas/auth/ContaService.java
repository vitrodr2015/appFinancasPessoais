package br.com.financas.auth;

import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import br.com.financas.config.AppPropriedades;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContaService {

    public record DadosDaConta(Long id, String nome, String email) {
        static DadosDaConta de(Usuario u) {
            return new DadosDaConta(u.getId(), u.getNome(), u.getEmail());
        }
    }

    public record Sessao(String token, Instant expiraEm, DadosDaConta usuario) {
    }

    private final UsuarioRepository usuarios;
    private final PasswordEncoder senhas;
    private final JwtEncoder jwt;
    private final AppPropriedades propriedades;
    private final Clock relogio;
    private final ApplicationEventPublisher eventos;
    private final List<DadosDoUsuario> modulos;
    private final String hashInexistente;

    ContaService(UsuarioRepository usuarios, PasswordEncoder senhas, JwtEncoder jwt, AppPropriedades propriedades,
            Clock relogio, ApplicationEventPublisher eventos, List<DadosDoUsuario> modulos) {
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.jwt = jwt;
        this.propriedades = propriedades;
        this.relogio = relogio;
        this.eventos = eventos;
        this.modulos = modulos; // o Spring entrega a lista já na ordem de @Order
        this.hashInexistente = senhas.encode("senha-que-ninguem-usa");
    }

    @Transactional
    public Sessao cadastrar(Pedidos.Cadastro pedido) {
        if (usuarios.existsByEmail(pedido.email())) {
            throw emailEmUso();
        }
        Usuario usuario = new Usuario(pedido.nome(), pedido.email(), senhas.encode(pedido.senha()),
                relogio.instant());
        try {
            usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            throw emailEmUso(); // dois cadastros ao mesmo tempo
        }
        eventos.publishEvent(new UsuarioCriado(usuario.getId()));
        return abrirSessao(usuario);
    }

    public Sessao entrar(Pedidos.Entrada pedido) {
        Usuario usuario = usuarios.findByEmail(pedido.email()).orElse(null);
        // confere um hash mesmo sem usuário, para a resposta demorar o mesmo nos dois casos
        boolean confere = senhas.matches(pedido.senha(), usuario == null ? hashInexistente : usuario.getSenhaHash());
        if (usuario == null || !confere) {
            throw new ErroDaApi(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos.", Map.of());
        }
        return abrirSessao(usuario);
    }

    public DadosDaConta consultar(Long usuarioId) {
        return usuarios.findById(usuarioId).map(DadosDaConta::de).orElseThrow(ErroDaApi::naoEncontrado);
    }

    /** RT08: apaga a conta e todos os dados dela, depois de conferir a senha. */
    @Transactional
    public void excluir(Long usuarioId, String senha) {
        // a trava impede que outra requisição crie dados deste usuário durante a exclusão
        Usuario usuario = usuarios.travar(usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
        if (!senhas.matches(senha, usuario.getSenhaHash())) {
            throw ErroDaApi.campoInvalido("senha", "Senha incorreta. Digite a senha que você usa para entrar.");
        }
        modulos.forEach(m -> m.apagarDoUsuario(usuarioId));
        usuarios.delete(usuario);
    }

    private static ErroDaApi emailEmUso() {
        return ErroDaApi.conflitoNoCampo("email",
                "Já existe uma conta com este e-mail. Entre ou recupere a senha.");
    }

    private Sessao abrirSessao(Usuario usuario) {
        Instant agora = relogio.instant();
        Instant expira = agora.plus(propriedades.jwt().validade());
        JwtClaimsSet dados = JwtClaimsSet.builder()
                .subject(usuario.getId().toString())
                .issuedAt(agora)
                .expiresAt(expira)
                .claim("ver", usuario.getVersaoToken())
                .build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), dados))
                .getTokenValue();
        return new Sessao(token, expira, DadosDaConta.de(usuario));
    }
}
