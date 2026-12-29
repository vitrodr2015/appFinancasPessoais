package br.com.financas.parcelamento;

import br.com.financas.categoria.Categoria;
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
class Parcelamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    /** Gravado só por quem cria os exemplos (RN14). */
    private boolean exemplo;
    private String nome;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "forma_pagamento_id")
    private FormaPagamento formaPagamento;
    private BigDecimal valorParcela;
    private int quantidade;
    private LocalDate data;
    private int jaPagas;

    protected Parcelamento() {
    }

    Parcelamento(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    void preencher(String nome, Categoria categoria, FormaPagamento formaPagamento, BigDecimal valorParcela,
            int quantidade, LocalDate data, int jaPagas) {
        this.nome = nome;
        this.categoria = categoria;
        this.formaPagamento = formaPagamento;
        this.valorParcela = valorParcela;
        this.quantidade = quantidade;
        this.data = data;
        this.jaPagas = jaPagas;
    }

    Cronograma cronograma() {
        return new Cronograma(data, quantidade, jaPagas, valorParcela, formaPagamento.diasDoCartao());
    }

    Long getId() {
        return id;
    }

    String getNome() {
        return nome;
    }

    Categoria getCategoria() {
        return categoria;
    }

    FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }

    BigDecimal getValorParcela() {
        return valorParcela;
    }

    int getQuantidade() {
        return quantidade;
    }

    LocalDate getData() {
        return data;
    }

    int getJaPagas() {
        return jaPagas;
    }

    boolean isExemplo() {
        return exemplo;
    }
}
