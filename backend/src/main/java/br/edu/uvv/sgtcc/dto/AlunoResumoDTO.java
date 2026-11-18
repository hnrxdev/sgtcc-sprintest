package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.Aluno;

/** Opção da lista "Aluno" no formulário de cadastro de TCC. */
public record AlunoResumoDTO(Long id, String nome, String matricula, String curso, String email) {

    public static AlunoResumoDTO de(Aluno aluno) {
        return new AlunoResumoDTO(aluno.getId(), aluno.getNome(), aluno.getMatricula(), aluno.getCurso(),
                aluno.getEmail());
    }
}
