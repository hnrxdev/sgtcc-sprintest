package br.edu.uvv.sgtcc.repository;

import br.edu.uvv.sgtcc.domain.ProfessorAvaliador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProfessorAvaliadorRepository extends JpaRepository<ProfessorAvaliador, Long> {

    List<ProfessorAvaliador> findAllByOrderByNomeAsc();
}
