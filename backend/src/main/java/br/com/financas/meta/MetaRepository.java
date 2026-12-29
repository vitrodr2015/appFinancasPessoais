package br.com.financas.meta;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface MetaRepository extends JpaRepository<MetaCategoria, Long> {

    List<MetaCategoria> findByUsuarioIdAndAnoAndMes(Long usuarioId, int ano, int mes);

    Optional<MetaCategoria> findByUsuarioIdAndCategoriaIdAndAnoAndMes(Long usuarioId, Long categoriaId, int ano,
            int mes);

    boolean existsByUsuarioIdAndCategoriaId(Long usuarioId, Long categoriaId);

    @Modifying
    @Query("delete from MetaCategoria m where m.usuarioId = :usuarioId")
    void apagarTodas(@Param("usuarioId") Long usuarioId);
}
