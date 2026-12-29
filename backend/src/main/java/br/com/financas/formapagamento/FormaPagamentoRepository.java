package br.com.financas.formapagamento;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FormaPagamentoRepository extends JpaRepository<FormaPagamento, Long> {

    List<FormaPagamento> findByUsuarioIdOrderByNomeNormalizado(Long usuarioId);

    Optional<FormaPagamento> findByIdAndUsuarioId(Long id, Long usuarioId);

    /** CAD-03: o cartão de exemplo não ocupa uma das vagas (RN14). */
    long countByUsuarioIdAndCartaoTrueAndExemploFalse(Long usuarioId);

    @Modifying
    @Query("delete from FormaPagamento f where f.usuarioId = :usuarioId")
    void apagarTodas(@Param("usuarioId") Long usuarioId);
}
