package br.com.financas.reserva;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** O plano da reserva do usuário. Quem nunca salvou tem o plano zerado. */
@Entity
public class PlanoReserva {

    static final int MESES_PADRAO = 6;

    @Id
    private Long usuarioId;
    private BigDecimal rendaInformada = BigDecimal.ZERO.setScale(2);
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private TipoAporte tipoAporte = TipoAporte.VALOR_FIXO;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private ModoReserva modo = ModoReserva.RESERVA_PRIMEIRO;
    private BigDecimal aporte = BigDecimal.ZERO.setScale(2);
    private BigDecimal jaGuardado = BigDecimal.ZERO.setScale(2);
    private int mesesDesejados = MESES_PADRAO;

    protected PlanoReserva() {
    }

    PlanoReserva(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    void preencher(BigDecimal rendaInformada, TipoAporte tipoAporte, ModoReserva modo, BigDecimal aporte,
            BigDecimal jaGuardado, int mesesDesejados) {
        this.rendaInformada = rendaInformada;
        this.tipoAporte = tipoAporte;
        this.modo = modo;
        this.aporte = aporte;
        this.jaGuardado = jaGuardado;
        this.mesesDesejados = mesesDesejados;
    }

    public BigDecimal getRendaInformada() {
        return rendaInformada;
    }

    public TipoAporte getTipoAporte() {
        return tipoAporte;
    }

    public ModoReserva getModo() {
        return modo;
    }

    public BigDecimal getAporte() {
        return aporte;
    }

    public BigDecimal getJaGuardado() {
        return jaGuardado;
    }

    public int getMesesDesejados() {
        return mesesDesejados;
    }
}
