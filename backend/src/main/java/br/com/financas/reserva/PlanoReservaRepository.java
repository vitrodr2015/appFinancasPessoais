package br.com.financas.reserva;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** A chave da tabela é o próprio usuário. */
interface PlanoReservaRepository extends JpaRepository<PlanoReserva, Long> {

    @Modifying
    @Query("delete from PlanoReserva p where p.usuarioId = :usuarioId")
    void apagarDoUsuario(@Param("usuarioId") Long usuarioId);
}
