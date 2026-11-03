package br.edu.uvv.sgtcc.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "professor_orientador")
public class ProfessorOrientador extends Usuario {

    protected ProfessorOrientador() {
    }

    public ProfessorOrientador(String nome, String email, String matricula, String senhaHash) {
        super(nome, email, matricula, senhaHash);
    }

    @Override
    public Perfil getPerfil() {
        return Perfil.ORIENTADOR;
    }
}
