package br.com.financas.configuracao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Configuracao {

    static final int LIMITE_PADRAO = 85;

    @Id
    private Long usuarioId;
    private int limiteAtencao;
    private int anoInicial;

    protected Configuracao() {
    }

    Configuracao(Long usuarioId, int limiteAtencao, int anoInicial) {
        this.usuarioId = usuarioId;
        this.limiteAtencao = limiteAtencao;
        this.anoInicial = anoInicial;
    }

    void alterar(int limiteAtencao, int anoInicial) {
        this.limiteAtencao = limiteAtencao;
        this.anoInicial = anoInicial;
    }

    public int getLimiteAtencao() {
        return limiteAtencao;
    }

    int getAnoInicial() {
        return anoInicial;
    }
}
