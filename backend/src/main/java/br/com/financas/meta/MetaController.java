package br.com.financas.meta;

import br.com.financas.comum.ErroDaApi;
import br.com.financas.lancamento.MesDaConsulta;
import br.com.financas.lancamento.TextoDoValor;
import br.com.financas.lancamento.ValorEmDinheiro;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.annotation.JsonDeserialize;

/** MET-05 a MET-07. */
@RestController
@RequestMapping("/api/v1/metas")
class MetaController {

    private static final Pattern ANO = Pattern.compile("20\\d\\d|210[0-2]");

    record Pedido(
            @NotNull(message = "Escolha a categoria.") Long categoriaId,
            @NotBlank(message = "Informe o mês.") String mes,
            @NotNull(message = "Informe a meta (pode ser 0).") @ValorEmDinheiro(aceitaZero = true)
            @JsonDeserialize(using = TextoDoValor.class)
            String valor) {
    }

    record Categoria(Long categoriaId, String categoria, boolean ativa, int peso,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal sugerida,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal meta,
            boolean editada) {

        static Categoria de(LinhaDeMeta l) {
            return new Categoria(l.categoria().getId(), l.categoria().getNome(), l.categoria().isAtiva(),
                    l.categoria().getPeso(), l.sugerida(), l.meta(), l.editada());
        }
    }

    record DoMes(String mes,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal renda,
            boolean rendaDasReceitasFixas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal aporte,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal disponivel,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal total,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal parcelas,
            List<Categoria> categorias) {

        static DoMes de(Orcamento o) {
            return new DoMes(o.mes().toString(), o.renda(), o.rendaDasReceitasFixas(), o.aporte(), o.disponivel(),
                    o.totalDasMetas(), o.parcelas(), o.linhas().stream().map(Categoria::de).toList());
        }
    }

    /** {@code mes} é nulo na linha do total do ano. */
    record Totais(String mes,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal renda,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal aporte,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal metas,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal parcelas) {
    }

    record DoAno(int ano, List<Totais> meses, Totais total) {
    }

    private final MetaService metas;
    private final OrcamentoService orcamentos;
    private final MesDaConsulta meses;
    private final Clock relogio;

    MetaController(MetaService metas, OrcamentoService orcamentos, MesDaConsulta meses, Clock relogio) {
        this.metas = metas;
        this.orcamentos = orcamentos;
        this.meses = meses;
        this.relogio = relogio;
    }

    @GetMapping
    DoMes doMes(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String mes) {
        return DoMes.de(orcamentos.doMes(usuarioId, meses.ler(mes)));
    }

    @GetMapping("/ano")
    DoAno doAno(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String ano) {
        int escolhido = lerAno(ano);
        List<Totais> linhas = orcamentos.doAno(usuarioId, escolhido).stream()
                .map(o -> new Totais(o.mes().toString(), o.renda(), o.aporte(), o.totalDasMetas(), o.parcelas()))
                .toList();
        Totais total = new Totais(null, somar(linhas, Totais::renda), somar(linhas, Totais::aporte),
                somar(linhas, Totais::metas), somar(linhas, Totais::parcelas));
        return new DoAno(escolhido, linhas, total);
    }

    @PutMapping
    DoMes alterar(@AuthenticationPrincipal Long usuarioId, @Valid @RequestBody Pedido pedido) {
        var mes = meses.ler(pedido.mes());
        // já validado: no máximo 2 casas, então setScale nunca arredonda
        metas.alterar(usuarioId, pedido.categoriaId(), mes, new BigDecimal(pedido.valor()).setScale(2));
        return DoMes.de(orcamentos.doMes(usuarioId, mes));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void voltarASugerida(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) String mes) {
        if (categoriaId == null) {
            throw ErroDaApi.campoInvalido("categoriaId", "Escolha a categoria.");
        }
        metas.apagar(usuarioId, categoriaId, meses.ler(mes));
    }

    private int lerAno(String ano) {
        if (ano == null) {
            return Year.now(relogio).getValue();
        }
        if (!ANO.matcher(ano).matches()) {
            throw ErroDaApi.campoInvalido("ano", "Informe um ano de 2000 a 2102.");
        }
        return Integer.parseInt(ano);
    }

    private static BigDecimal somar(List<Totais> linhas, Function<Totais, BigDecimal> campo) {
        return linhas.stream().map(campo).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
