package br.edu.uvv.sgtcc.repository;

import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.domain.ProfessorOrientador;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @Query("select p from ProfessorOrientador p where p.id <> :orientadorId order by p.nome, p.id")
    List<ProfessorOrientador> listarOutrosOrientadores(@Param("orientadorId") Long orientadorId);

    Optional<Usuario> findByMatricula(String matricula);

    boolean existsByMatricula(String matricula);

    boolean existsByEmail(String email);
}
