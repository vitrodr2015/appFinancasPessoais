package br.com.financas.categoria;

/** Todo módulo que grava algo com categoria implementa esta interface, para o tipo dela não mudar depois. */
public interface UsoDeCategoria {

    boolean usaCategoria(Long usuarioId, Long categoriaId);
}
