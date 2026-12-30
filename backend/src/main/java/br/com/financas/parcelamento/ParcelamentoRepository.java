package br.com.financas.parcelamento;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ParcelamentoRepository extends JpaRepository<Parcelamento, Long> {

    @Query("""
            select p from Parcelamento p join fetch p.categoria join fetch p.formaPagamento
            where p.usuarioId = :usuarioId order by p.id""")
    List<Parcelamento> doUsuario(@Param("usuarioId") Long usuarioId);

    Optional<Parcelamento> findByIdAndUsuarioId(Long id, Long usuarioId);

    boolean existsByUsuarioIdAndCategoriaId(Long usuarioId, Long categoriaId);

    boolean existsByUsuarioIdAndExemploFalse(Long usuarioId);

    @Modifying
    @Query("delete from Parcelamento p where p.usuarioId = :usuarioId")
    void apagarTodos(@Param("usuarioId") Long usuarioId);
}
