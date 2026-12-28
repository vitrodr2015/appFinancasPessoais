package br.com.financas.auth;

/** Publicado dentro da transação do cadastro, para os módulos criarem o que é padrão de um usuário novo. */
public record UsuarioCriado(Long usuarioId) {
}
