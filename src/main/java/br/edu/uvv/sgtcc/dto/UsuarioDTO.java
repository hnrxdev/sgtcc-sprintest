package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.Aluno;
import br.edu.uvv.sgtcc.domain.Perfil;
import br.edu.uvv.sgtcc.domain.ProfessorAvaliador;
import br.edu.uvv.sgtcc.domain.Usuario;

public record UsuarioDTO(
        Long id,
        String nome,
        String email,
        String matricula,
        Perfil perfil,
        String curso,
        String instituicao) {

    public static UsuarioDTO de(Usuario usuario) {
        String curso = usuario instanceof Aluno aluno ? aluno.getCurso() : null;
        String instituicao = usuario instanceof ProfessorAvaliador avaliador ? avaliador.getInstituicao() : null;
        return new UsuarioDTO(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getMatricula(),
                usuario.getPerfil(), curso, instituicao);
    }
}
