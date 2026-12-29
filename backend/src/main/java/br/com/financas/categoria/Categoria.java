package br.com.financas.categoria;

import br.com.financas.comum.Nomes;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class Categoria {

    static final int PESO_PADRAO = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    /** Gravado só por quem cria os exemplos (RN14). */
    private boolean exemplo;
    private String nome;
    private String nomeNormalizado;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private TipoCategoria tipo;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Natureza natureza;
    private int peso = PESO_PADRAO;
    private boolean ativa = true;

    protected Categoria() {
    }

    Categoria(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    /** Peso só existe em categoria de despesa (CAD-07); sem informar, mantém o atual. */
    void preencher(String nome, TipoCategoria tipo, Natureza natureza, Integer peso) {
        this.nome = nome;
        this.nomeNormalizado = Nomes.comparavel(nome);
        this.tipo = tipo;
        this.natureza = natureza;
        if (tipo != TipoCategoria.DESPESA) {
            this.peso = PESO_PADRAO;
        } else if (peso != null) {
            this.peso = peso;
        }
    }

    void definirAtiva(boolean ativa) {
        this.ativa = ativa;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public TipoCategoria getTipo() {
        return tipo;
    }

    public Natureza getNatureza() {
        return natureza;
    }

    public int getPeso() {
        return peso;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public boolean isExemplo() {
        return exemplo;
    }
}
