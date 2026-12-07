package br.edu.uvv.sgtcc.repository;

import br.edu.uvv.sgtcc.domain.ConviteBanca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ConviteBancaRepository extends JpaRepository<ConviteBanca, Long> {

    /** Só o id: o convite em si deve ser lido depois de bloquear o TCC, para não vir desatualizado. */
    @Query("select c.tcc.id from ConviteBanca c where c.id = :conviteId")
    Optional<Long> buscarTccId(@Param("conviteId") Long conviteId);
}
