package br.com.financas.fixo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface FixoRepository extends JpaRepository<Fixo, Long> {

    @Query("""
            select f from Fixo f join fetch f.categoria join fetch f.formaPagamento
            where f.usuarioId = :usuarioId order by f.id""")
    List<Fixo> doUsuario(@Param("usuarioId") Long usuarioId);

    Optional<Fixo> findByIdAndUsuarioId(Long id, Long usuarioId);

    boolean existsByUsuarioIdAndCategoriaId(Long usuarioId, Long categoriaId);

    boolean existsByUsuarioIdAndExemploFalse(Long usuarioId);

    @Modifying
    @Query("delete from Fixo f where f.usuarioId = :usuarioId")
    void apagarTodos(@Param("usuarioId") Long usuarioId);
}
