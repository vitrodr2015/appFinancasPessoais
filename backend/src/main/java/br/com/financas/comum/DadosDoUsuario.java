package br.com.financas.comum;

/**
 * Todo módulo que grava dados de um usuário implementa esta interface, para a exclusão da conta (RT08).
 * A ordem ({@code @Order}) apaga primeiro quem referencia: registros de movimento (lançamentos, fixos...)
 * usam um número menor que {@link #CADASTROS}. O teste ExclusaoDeContaTest falha se uma tabela ficar de fora.
 */
public interface DadosDoUsuario {

    int CADASTROS = 100;

    void apagarDoUsuario(Long usuarioId);
}
