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
 * Aviso exibido no sininho do sistema. Substitui o grupo de WhatsApp para os
 * avisos do fluxo (entrega enviada, versão final recebida, cópia para o orientador...).
 */
@Entity
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "destinatario_id")
    private Usuario destinatario;

    @Column(nullable = false, length = 1000)
    private String mensagem;

    /** TCC relacionado, para o front-end poder abrir a tela certa ao clicar. */
    private Long tccId;

    @Enumerated(EnumType.STRING)
    private TipoEvento tipoEvento;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Column(nullable = false)
    private boolean lida;

    protected Notificacao() {
    }

    public Notificacao(Usuario destinatario, String mensagem, Long tccId, LocalDateTime dataHora) {
        this(destinatario, mensagem, tccId, dataHora, null);
    }

    public Notificacao(Usuario destinatario, String mensagem, Long tccId, LocalDateTime dataHora, TipoEvento tipoEvento) {
        this.destinatario = destinatario;
        this.mensagem = mensagem;
        this.tccId = tccId;
        this.dataHora = dataHora;
        this.tipoEvento = tipoEvento;
    }

    public void marcarComoLida() {
        this.lida = true;
    }

    public boolean pertenceA(Long usuarioId) {
        return destinatario.mesmoUsuario(usuarioId);
    }

    public Long getId() {
        return id;
    }

    public String getMensagem() {
        return mensagem;
    }

    public Long getTccId() {
        return tccId;
    }

    public TipoEvento getTipoEvento() {
        return tipoEvento;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public boolean isLida() {
        return lida;
    }
}
