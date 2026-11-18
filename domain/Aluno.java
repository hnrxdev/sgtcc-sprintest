package br.edu.uvv.sgtcc.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "aluno")
public class Aluno extends Usuario {

    private String curso;

    private String cpf;

    private LocalDate dataNascimento;

    protected Aluno() {
    }

    public Aluno(String nome, String email, String matricula, String senhaHash,
                 String curso, String cpf, LocalDate dataNascimento) {
        super(nome, email, matricula, senhaHash);
        this.curso = curso;
        this.cpf = cpf;
        this.dataNascimento = dataNascimento;
    }

    @Override
    public Perfil getPerfil() {
        return Perfil.ALUNO;
    }

    public String getCurso() {
        return curso;
    }

    public String getCpf() {
        return cpf;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }
}
