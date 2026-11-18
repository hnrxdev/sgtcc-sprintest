package br.edu.uvv.sgtcc.repository;

import br.edu.uvv.sgtcc.domain.Aluno;
import br.edu.uvv.sgtcc.domain.SituacaoTcc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AlunoRepository extends JpaRepository<Aluno, Long> {

    /** Sprint 5 — alunos que podem receber um TCC novo (não têm nenhum em andamento). */
    @Query("select a from Aluno a where not exists ("
            + "select t from Tcc t where t.aluno = a and t.situacao = :situacao) order by a.nome")
    List<Aluno> listarSemTccNaSituacao(@Param("situacao") SituacaoTcc situacao);
}
