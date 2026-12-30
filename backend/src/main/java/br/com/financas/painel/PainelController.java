package br.com.financas.painel;

import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.CategoriaService;
import br.com.financas.conferencia.Conferencia;
import br.com.financas.conferencia.ConferenciaService;
import br.com.financas.configuracao.ConfiguracaoService;
import br.com.financas.formapagamento.FormaPagamento;
import br.com.financas.fixo.FixoService;
import br.com.financas.formapagamento.FormaPagamentoService;
import br.com.financas.lancamento.LancamentoDto;
import br.com.financas.lancamento.LancamentoService;
import br.com.financas.lancamento.ItemAutomatico;
import br.com.financas.lancamento.ItemDoMes;
import br.com.financas.lancamento.MesDaConsulta;
import br.com.financas.lancamento.ResumoDoMes;
import br.com.financas.mes.MesMontado;
import br.com.financas.mes.MontadorDoMes;
import br.com.financas.parcelamento.Divida;
import br.com.financas.parcelamento.ParcelamentoService;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * VIS-02 a VIS-10, CAD-04 e LAN-06: tudo o que a visão geral mostra, numa consulta só. A dívida parcelada é a
 * partir de hoje, qualquer que seja o mês consultado. Exemplos aparecem só nas listas (RN14).
 */
@RestController
@RequestMapping("/api/v1/painel")
class PainelController {

    static final int RECENTES = 5;

    record Painel(String mes, @JsonUnwrapped ResumoDoMes resumo, int quantidade, List<LancamentoDto> recentes,
            List<ItemAutomatico> automaticos, List<Fatura> faturas, Divida divida, Graficos.Comparacao variacao,
            List<Graficos.MesDoHistorico> historico, List<Graficos.DespesaDaCategoria> despesasPorCategoria,
            Graficos.DemaisDespesas demaisDespesas,
            Graficos.Indicadores indicadores, List<Graficos.PorNatureza> natureza, boolean primeiroUso,
            boolean temExemplos, Atencao atencao) {
    }

    private final MontadorDoMes montador;
    private final ParcelamentoService parcelamentos;
    private final FormaPagamentoService formas;
    private final CategoriaService categorias;
    private final ConferenciaService conferencia;
    private final ConfiguracaoService configuracoes;
    private final LancamentoService lancamentos;
    private final FixoService fixos;
    private final MesDaConsulta meses;

    PainelController(MontadorDoMes montador, ParcelamentoService parcelamentos, FormaPagamentoService formas,
            CategoriaService categorias, ConferenciaService conferencia, ConfiguracaoService configuracoes,
            LancamentoService lancamentos, FixoService fixos, MesDaConsulta meses) {
        this.montador = montador;
        this.parcelamentos = parcelamentos;
        this.formas = formas;
        this.categorias = categorias;
        this.conferencia = conferencia;
        this.configuracoes = configuracoes;
        this.lancamentos = lancamentos;
        this.fixos = fixos;
        this.meses = meses;
    }

    @GetMapping
    Painel consultar(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String mes) {
        YearMonth escolhido = meses.ler(mes);
        MesMontado montado = montador.montar(usuarioId, escolhido);
        List<ItemDoMes> itens = montado.itens();
        ResumoDoMes resumo = ResumoDoMes.de(itens);

        // VIS-04: os 12 meses que terminam no escolhido; o penúltimo serve à variação (VIS-03)
        List<ResumoDoMes> historico = new ArrayList<>();
        for (int atras = Graficos.MESES - 1; atras > 0; atras--) {
            historico.add(ResumoDoMes.de(montador.montar(usuarioId, escolhido.minusMonths(atras)).itens()));
        }
        ResumoDoMes anterior = historico.getLast();
        historico.add(resumo);

        Conferencia conferido = conferencia.doMes(usuarioId, escolhido);
        List<Categoria> todasCategorias = categorias.listar(usuarioId);
        List<FormaPagamento> todasFormas = formas.listar(usuarioId);

        List<Fatura> faturas = Fatura.doMes(todasFormas, itens, escolhido);
        List<Graficos.DespesaDaCategoria> porCategoria = Graficos.despesasPorCategoria(itens, resumo.despesas());

        return new Painel(escolhido.toString(), resumo, montado.lancamentos().size(),
                montado.lancamentosParaListar().stream().limit(RECENTES).toList(), montado.automaticosParaListar(),
                faturas, parcelamentos.divida(usuarioId),
                new Graficos.Comparacao(escolhido.minusMonths(1).toString(),
                        Graficos.Variacao.entre(anterior.receitas(), resumo.receitas()),
                        Graficos.Variacao.entre(anterior.despesas(), resumo.despesas())),
                Graficos.historico(escolhido, historico),
                porCategoria,
                Graficos.demaisDespesas(porCategoria, resumo.despesas()),
                Graficos.indicadores(conferido, configuracoes.consultar(usuarioId).getLimiteAtencao()),
                Graficos.porNatureza(conferido),
                // VIS-10: primeiro uso é não ter lançamento, fixo ou parcelamento próprio
                !lancamentos.temRegistro(usuarioId) && !fixos.temRegistro(usuarioId)
                        && !parcelamentos.temRegistro(usuarioId),
                todasCategorias.stream().anyMatch(Categoria::isExemplo),
                Atencao.de(faturas, conferido, parcelamentos.atrasadas(usuarioId)));
    }
}
