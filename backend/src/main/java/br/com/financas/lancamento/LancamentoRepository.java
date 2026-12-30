package br.com.financas.lancamento;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface LancamentoRepository extends JpaRepository<Lancamento, Long> {

    /** Mais novos primeiro. */
    @Query("""
            select l from Lancamento l join fetch l.categoria join fetch l.formaPagamento
            where l.usuarioId = :usuarioId and l.data between :inicio and :fim
            order by l.data desc, l.id desc""")
    List<Lancamento> entreDatas(@Param("usuarioId") Long usuarioId, @Param("inicio") LocalDate inicio,
            @Param("fim") LocalDate fim);

    /** Guardar e retirar até a data, para o saldo da reserva. */
    @Query("""
            select l from Lancamento l join fetch l.categoria c join fetch l.formaPagamento
            where l.usuarioId = :usuarioId and l.data <= :fim
              and c.tipo in (br.com.financas.categoria.TipoCategoria.GUARDAR,
                             br.com.financas.categoria.TipoCategoria.RETIRAR)""")
    List<Lancamento> daReservaAte(@Param("usuarioId") Long usuarioId, @Param("fim") LocalDate fim);

    Optional<Lancamento> findByIdAndUsuarioId(Long id, Long usuarioId);

    boolean existsByUsuarioIdAndCategoriaId(Long usuarioId, Long categoriaId);

    boolean existsByUsuarioIdAndExemploFalse(Long usuarioId);

    @Modifying
    @Query("delete from Lancamento l where l.usuarioId = :usuarioId")
    void apagarTodos(@Param("usuarioId") Long usuarioId);
}
