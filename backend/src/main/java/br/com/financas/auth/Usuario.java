package br.com.financas.auth;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;

@Entity
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String email;
    private String senhaHash;
    private int versaoToken;
    private Instant criadoEm;

    protected Usuario() {
    }

    Usuario(String nome, String email, String senhaHash, Instant criadoEm) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.criadoEm = criadoEm;
    }

    /** Trocar a senha invalida os tokens já emitidos. */
    void trocarSenha(String novoHash) {
        this.senhaHash = novoHash;
        this.versaoToken++;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    String getSenhaHash() {
        return senhaHash;
    }

    int getVersaoToken() {
        return versaoToken;
    }
}
