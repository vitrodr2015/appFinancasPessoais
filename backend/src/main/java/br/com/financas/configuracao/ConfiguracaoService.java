package br.com.financas.configuracao;

import br.com.financas.auth.UsuarioCriado;
import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import java.time.Clock;
import java.time.Year;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Order(DadosDoUsuario.CADASTROS)
@Transactional
public class ConfiguracaoService implements DadosDoUsuario {

    private final ConfiguracaoRepository configuracoes;
    private final Clock relogio;

    ConfiguracaoService(ConfiguracaoRepository configuracoes, Clock relogio) {
        this.configuracoes = configuracoes;
        this.relogio = relogio;
    }

    /** O ano inicial é o do cadastro e não anda sozinho na virada do ano. */
    @EventListener
    void criarPadrao(UsuarioCriado evento) {
        configuracoes.save(new Configuracao(evento.usuarioId(), Configuracao.LIMITE_PADRAO,
                Year.now(relogio).getValue()));
    }

    @Transactional(readOnly = true)
    public Configuracao consultar(Long usuarioId) {
        return configuracoes.findById(usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
    }

    Configuracao alterar(Long usuarioId, int limiteAtencao, int anoInicial) {
        Configuracao configuracao = consultar(usuarioId);
        configuracao.alterar(limiteAtencao, anoInicial);
        return configuracao;
    }

    @Override
    public void apagarDoUsuario(Long usuarioId) {
        configuracoes.apagarDoUsuario(usuarioId);
    }
}
