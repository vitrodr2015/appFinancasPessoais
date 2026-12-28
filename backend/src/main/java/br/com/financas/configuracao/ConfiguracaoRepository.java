package br.com.financas.configuracao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** A chave da tabela é o próprio usuário. */
public interface ConfiguracaoRepository extends JpaRepository<Configuracao, Long> {

    @Modifying
    @Query("delete from Configuracao c where c.usuarioId = :usuarioId")
    void apagarDoUsuario(@Param("usuarioId") Long usuarioId);
}
