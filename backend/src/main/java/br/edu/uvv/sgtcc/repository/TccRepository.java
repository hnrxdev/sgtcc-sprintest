package br.edu.uvv.sgtcc.repository;

import br.edu.uvv.sgtcc.domain.SituacaoConvite;
import br.edu.uvv.sgtcc.domain.SituacaoTcc;
import br.edu.uvv.sgtcc.domain.Tcc;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TccRepository extends JpaRepository<Tcc, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tcc t where t.id = :tccId")
    Optional<Tcc> buscarParaAlteracao(@Param("tccId") Long tccId);

    /** TCC mais recente do aluno (um aluno pode ter tido um TCC reprovado antes). */
    Optional<Tcc> findFirstByAlunoIdOrderByIdDesc(Long alunoId);

    /** Sprint 5 — regra "um aluno só pode ter um TCC em andamento". */
    boolean existsByAlunoIdAndSituacao(Long alunoId, SituacaoTcc situacao);

    @Query("select t from Tcc t join fetch t.aluno al where t.orientador.id = :orientadorId order by al.nome")
    List<Tcc> listarPorOrientador(@Param("orientadorId") Long orientadorId);

    @Query("select t from Tcc t join t.versaoFinal v join v.avaliadores a "
            + "where a.id = :avaliadorId order by v.dataEncaminhamento desc")
    List<Tcc> listarPorAvaliador(@Param("avaliadorId") Long avaliadorId);

    /** Sprint 7 — TCCs em que o avaliador tem convite pendente/aceito ou já recebeu a versão final. */
    @Query("select distinct t from Tcc t left join t.convites c left join t.versaoFinal v left join v.avaliadores a "
            + "where (c.avaliador.id = :avaliadorId and c.situacao in :situacoes) or a.id = :avaliadorId "
            + "order by t.id desc")
    List<Tcc> listarBancasDoAvaliador(@Param("avaliadorId") Long avaliadorId,
                                      @Param("situacoes") Collection<SituacaoConvite> situacoes);
}
