package br.edu.uvv.sgtcc.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

/**
 * Classe base (abstrata) de todos os usuários do sistema.
 * <p>
 * Usa herança JOINED: cada subclasse (Aluno, ProfessorOrientador, ProfessorAvaliador)
 * tem a sua própria tabela, ligada à tabela "usuario" pela chave primária,
 * exatamente como no DER da Sprint 1.
 */
@Entity
@Table(name = "usuario")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, unique = true)
    private String matricula;

    @Column(nullable = false)
    private String senhaHash;

    protected Usuario() {
        // exigido pelo JPA
    }

    protected Usuario(String nome, String email, String matricula, String senhaHash) {
        this.nome = nome;
        this.email = email;
        this.matricula = matricula;
        this.senhaHash = senhaHash;
    }

    /** Polimorfismo: cada tipo de usuário informa o seu próprio perfil. */
    public abstract Perfil getPerfil();

    public boolean mesmoUsuario(Long outroId) {
        return id != null && id.equals(outroId);
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getMatricula() {
        return matricula;
    }

    public String getSenhaHash() {
        return senhaHash;
    }
}
