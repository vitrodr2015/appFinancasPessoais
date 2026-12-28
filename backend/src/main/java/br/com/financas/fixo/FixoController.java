package br.com.financas.fixo;

import br.com.financas.comum.Nomes;
import br.com.financas.lancamento.MesDaConsulta;
import br.com.financas.lancamento.TextoDoValor;
import br.com.financas.lancamento.ValorEmDinheiro;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.YearMonth;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.annotation.JsonDeserialize;

@RestController
@RequestMapping("/api/v1/fixos")
class FixoController {

    private static final String MES = "(20\\d\\d|210[0-2])-(0[1-9]|1[0-2])";
    private static final String COMO_INFORMAR_O_MES = "Informe o mês como AAAA-MM, por exemplo 2027-03.";
    private static final String DIA = "Informe um dia de 1 a 31.";

    record Pedido(
            @NotBlank(message = "Informe o nome.")
            @Size(max = 100, message = "O nome pode ter no máximo 100 caracteres.")
            String nome,
            @NotNull(message = "Escolha a categoria.") Long categoriaId,
            @NotNull(message = "Escolha a forma de pagamento.") Long formaPagamentoId,
            @NotNull(message = "Informe o valor.") @ValorEmDinheiro
            @JsonDeserialize(using = TextoDoValor.class)
            String valor,
            @NotNull(message = "Informe o dia.") @Min(value = 1, message = DIA) @Max(value = 31, message = DIA)
            Integer dia,
            @NotBlank(message = "Informe o mês de início.")
            @Pattern(regexp = MES, message = COMO_INFORMAR_O_MES)
            String inicio,
            @Pattern(regexp = MES, message = COMO_INFORMAR_O_MES) String fim) {

        Pedido {
            nome = Nomes.limpar(nome);
            // campo deixado em branco: não informado
            inicio = inicio == null || inicio.isBlank() ? null : inicio;
            fim = fim == null || fim.isBlank() ? null : fim;
        }
    }

    record Lista(String mes, List<FixoDto> fixos) {
    }

    private final FixoService fixos;
    private final MesDaConsulta meses;

    FixoController(FixoService fixos, MesDaConsulta meses) {
        this.fixos = fixos;
        this.meses = meses;
    }

    @GetMapping
    Lista listar(@AuthenticationPrincipal Long usuarioId, @RequestParam(required = false) String mes) {
        YearMonth escolhido = meses.ler(mes);
        return new Lista(escolhido.toString(), fixos.listar(usuarioId, escolhido));
    }

    @GetMapping("/{id}")
    FixoDto consultar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        return fixos.consultar(usuarioId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    FixoDto criar(@AuthenticationPrincipal Long usuarioId, @Valid @RequestBody Pedido pedido) {
        return fixos.criar(usuarioId, pedido);
    }

    @PutMapping("/{id}")
    FixoDto editar(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id,
            @Valid @RequestBody Pedido pedido) {
        return fixos.editar(usuarioId, id, pedido);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@AuthenticationPrincipal Long usuarioId, @PathVariable Long id) {
        fixos.excluir(usuarioId, id);
    }
}
