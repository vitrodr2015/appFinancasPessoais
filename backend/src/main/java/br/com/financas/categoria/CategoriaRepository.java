package br.com.financas.categoria;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    List<Categoria> findByUsuarioIdOrderByNomeNormalizado(Long usuarioId);

    Optional<Categoria> findByIdAndUsuarioId(Long id, Long usuarioId);

    /** Trava a linha até o fim da transação: ninguém usa a categoria enquanto o tipo é conferido. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Categoria c where c.id = :id and c.usuarioId = :usuarioId")
    Optional<Categoria> travar(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    @Modifying
    @Query("delete from Categoria c where c.usuarioId = :usuarioId")
    void apagarTodas(@Param("usuarioId") Long usuarioId);
}
