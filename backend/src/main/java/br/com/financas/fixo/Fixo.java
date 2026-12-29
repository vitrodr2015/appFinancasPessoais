package br.com.financas.fixo;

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
import java.time.YearMonth;

@Entity
class Fixo {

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
    private BigDecimal valor;
    private int dia;
    private LocalDate inicio;
    private LocalDate fim;

    protected Fixo() {
    }

    Fixo(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    void preencher(String nome, Categoria categoria, FormaPagamento formaPagamento, BigDecimal valor, int dia,
            YearMonth inicio, YearMonth fim) {
        this.nome = nome;
        this.categoria = categoria;
        this.formaPagamento = formaPagamento;
        this.valor = valor;
        this.dia = dia;
        this.inicio = inicio.atDay(1);
        this.fim = fim == null ? null : fim.atDay(1);
    }

    CalendarioDoFixo calendario() {
        return new CalendarioDoFixo(dia, getInicio(), getFim(), formaPagamento.diasDoCartao());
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

    BigDecimal getValor() {
        return valor;
    }

    int getDia() {
        return dia;
    }

    YearMonth getInicio() {
        return YearMonth.from(inicio);
    }

    YearMonth getFim() {
        return fim == null ? null : YearMonth.from(fim);
    }

    boolean isExemplo() {
        return exemplo;
    }
}
