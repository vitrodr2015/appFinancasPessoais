package br.com.financas.reserva;

import br.com.financas.comum.DadosDoUsuario;
import br.com.financas.comum.ErroDaApi;
import java.math.BigDecimal;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Order(DadosDoUsuario.CADASTROS)
@Transactional
public class PlanoReservaService implements DadosDoUsuario {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final PlanoReservaRepository planos;

    PlanoReservaService(PlanoReservaRepository planos) {
        this.planos = planos;
    }

    @Transactional(readOnly = true)
    public PlanoReserva consultar(Long usuarioId) {
        return planos.findById(usuarioId).orElseGet(() -> new PlanoReserva(usuarioId));
    }

    PlanoReserva salvar(Long usuarioId, PlanoReservaController.Pedido pedido) {
        BigDecimal aporte = centavos(pedido.aporte());
        if (pedido.tipoAporte() == TipoAporte.PERCENTUAL && aporte.compareTo(CEM) > 0) {
            throw ErroDaApi.campoInvalido("aporte", "Informe um percentual de 0 a 100.");
        }
        PlanoReserva plano = consultar(usuarioId);
        plano.preencher(centavos(pedido.rendaInformada()), pedido.tipoAporte(), pedido.modo(), aporte,
                centavos(pedido.jaGuardado()), pedido.mesesDesejados());
        return planos.save(plano);
    }

    @Override
    public void apagarDoUsuario(Long usuarioId) {
        planos.apagarDoUsuario(usuarioId);
    }

    // o pedido já foi validado: no máximo 2 casas, então setScale nunca arredonda
    private static BigDecimal centavos(String valor) {
        return new BigDecimal(valor).setScale(2);
    }
}
