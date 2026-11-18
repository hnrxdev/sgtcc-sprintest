package br.edu.uvv.sgtcc.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Professor que compõe a banca avaliadora. Pode ser de outra instituição
 * (avaliador externo), por isso guarda a instituição.
 */
@Entity
@Table(name = "professor_avaliador")
public class ProfessorAvaliador extends Usuario {

    private String instituicao;

    protected ProfessorAvaliador() {
    }

    public ProfessorAvaliador(String nome, String email, String matricula, String senhaHash, String instituicao) {
        super(nome, email, matricula, senhaHash);
        this.instituicao = instituicao;
    }

    @Override
    public Perfil getPerfil() {
        return Perfil.AVALIADOR;
    }

    public String getInstituicao() {
        return instituicao;
    }
}
