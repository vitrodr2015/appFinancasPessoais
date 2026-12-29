package br.com.financas.lancamento;

import br.com.financas.categoria.Categoria;
import br.com.financas.categoria.TipoCategoria;
import br.com.financas.formapagamento.FormaPagamento;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
class Lancamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    /** Gravado só por quem cria os exemplos (RN14). */
    private boolean exemplo;
    private LocalDate data;
    private String descricao;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "forma_pagamento_id")
    private FormaPagamento formaPagamento;
    private BigDecimal valor;
    private String observacao;

    protected Lancamento() {
    }

    Lancamento(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    void preencher(LocalDate data, String descricao, BigDecimal valor, String observacao) {
        this.data = data;
        this.descricao = descricao;
        this.valor = valor;
        this.observacao = observacao;
    }

    void classificar(Categoria categoria) {
        this.categoria = categoria;
    }

    void pagarCom(FormaPagamento formaPagamento) {
        this.formaPagamento = formaPagamento;
    }

    /** RN01: o tipo vem sempre da categoria. */
    TipoCategoria getTipo() {
        return categoria.getTipo();
    }

    Long getId() {
        return id;
    }

    LocalDate getData() {
        return data;
    }

    String getDescricao() {
        return descricao;
    }

    Categoria getCategoria() {
        return categoria;
    }

    FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }

    BigDecimal getValor() {
        return valor;
    }

    String getObservacao() {
        return observacao;
    }

    boolean isExemplo() {
        return exemplo;
    }
}
