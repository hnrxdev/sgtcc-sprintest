package br.edu.uvv.sgtcc.repository;

import br.edu.uvv.sgtcc.domain.SituacaoTcc;
import br.edu.uvv.sgtcc.domain.Tcc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TccRepository extends JpaRepository<Tcc, Long> {

    /** TCC mais recente do aluno (um aluno pode ter tido um TCC cancelado antes). */
    Optional<Tcc> findFirstByAlunoIdOrderByIdDesc(Long alunoId);

    /** Sprint 5 — regra "um aluno só pode ter um TCC em andamento". */
    boolean existsByAlunoIdAndSituacao(Long alunoId, SituacaoTcc situacao);

    @Query("select t from Tcc t join fetch t.aluno al where t.orientador.id = :orientadorId order by al.nome")
    List<Tcc> listarPorOrientador(@Param("orientadorId") Long orientadorId);

    @Query("select t from Tcc t join t.versaoFinal v join v.avaliadores a "
            + "where a.id = :avaliadorId order by v.dataEncaminhamento desc")
    List<Tcc> listarPorAvaliador(@Param("avaliadorId") Long avaliadorId);
}
