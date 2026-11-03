package br.edu.uvv.sgtcc.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Um evento no histórico do TCC (entidade HISTORICO do DER).
 * Guarda o nome do autor como texto para que o histórico continue legível
 * mesmo depois de uma troca de orientador.
 */
@Entity
@Table(name = "historico")
public class RegistroHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tcc_id")
    private Tcc tcc;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoEvento tipoEvento;

    @Column(nullable = false, length = 2000)
    private String descricao;

    @Column(nullable = false)
    private String autor;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    protected RegistroHistorico() {
    }

    RegistroHistorico(Tcc tcc, TipoEvento tipoEvento, String descricao, String autor, LocalDateTime dataHora) {
        this.tcc = tcc;
        this.tipoEvento = tipoEvento;
        this.descricao = descricao;
        this.autor = autor;
        this.dataHora = dataHora;
    }

    public Long getId() {
        return id;
    }

    public TipoEvento getTipoEvento() {
        return tipoEvento;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getAutor() {
        return autor;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }
}
