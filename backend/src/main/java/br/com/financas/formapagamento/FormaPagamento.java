package br.com.financas.formapagamento;

import br.com.financas.comum.Nomes;
import br.com.financas.fatura.DiasDoCartao;
import br.com.financas.fatura.RegraDeFatura;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDate;
import java.time.YearMonth;

@Entity
public class FormaPagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    /** Gravado só por quem cria os exemplos (RN14). */
    private boolean exemplo;
    private String nome;
    private String nomeNormalizado;
    private boolean ativa = true;
    private boolean cartao;
    private Integer diaFechamento;
    private Integer diaVencimento;

    protected FormaPagamento() {
    }

    FormaPagamento(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    void renomear(String nome) {
        this.nome = nome;
        this.nomeNormalizado = Nomes.comparavel(nome);
    }

    void definirAtiva(boolean ativa) {
        this.ativa = ativa;
    }

    void tornarCartao(int diaFechamento, int diaVencimento) {
        this.cartao = true;
        this.diaFechamento = diaFechamento;
        this.diaVencimento = diaVencimento;
    }

    void tornarComum() {
        this.cartao = false;
        this.diaFechamento = null;
        this.diaVencimento = null;
    }

    /** {@code null} fora do cartão. */
    public DiasDoCartao diasDoCartao() {
        return cartao ? new DiasDoCartao(diaFechamento, diaVencimento) : null;
    }

    /** RN02: quando vence a fatura de uma compra feita nesta data. {@code null} fora do cartão. */
    public LocalDate faturaVenceEm(LocalDate compra) {
        return cartao ? RegraDeFatura.vencimento(compra, diaFechamento, diaVencimento) : null;
    }

    /** O mês em que um gasto desta data conta: o do vencimento da fatura ou, fora do cartão, o da data. */
    public YearMonth mesEmQueConta(LocalDate data) {
        return YearMonth.from(cartao ? faturaVenceEm(data) : data);
    }

    /** O vencimento da fatura do mês. Só para cartão. */
    public LocalDate vencimentoNoMes(YearMonth mes) {
        return RegraDeFatura.noDia(mes, diaVencimento);
    }

    public boolean isCartao() {
        return cartao;
    }

    public Integer getDiaFechamento() {
        return diaFechamento;
    }

    public Integer getDiaVencimento() {
        return diaVencimento;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public boolean isExemplo() {
        return exemplo;
    }
}
