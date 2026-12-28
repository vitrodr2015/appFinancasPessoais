package br.com.financas.formapagamento;

import br.com.financas.comum.Nomes;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class FormaPagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    private String nome;
    private String nomeNormalizado;
    private boolean ativa = true;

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

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public boolean isAtiva() {
        return ativa;
    }
}
