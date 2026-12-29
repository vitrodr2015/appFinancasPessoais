package br.com.financas.meta;

import br.com.financas.categoria.Categoria;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.YearMonth;

/** Uma meta alterada à mão. Sem registro, vale a sugerida (RN11). */
@Entity
class MetaCategoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;
    private int ano;
    private int mes;
    private BigDecimal valor;

    protected MetaCategoria() {
    }

    MetaCategoria(Long usuarioId, Categoria categoria, YearMonth quando) {
        this.usuarioId = usuarioId;
        this.categoria = categoria;
        this.ano = quando.getYear();
        this.mes = quando.getMonthValue();
    }

    void definirValor(BigDecimal valor) {
        this.valor = valor;
    }

    Categoria getCategoria() {
        return categoria;
    }

    BigDecimal getValor() {
        return valor;
    }
}
