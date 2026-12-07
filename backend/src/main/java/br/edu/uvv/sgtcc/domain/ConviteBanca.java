package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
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
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * Sprint 7 — convite para um professor avaliador compor a banca de um TCC.
 * Pertence ao agregado Tcc: só muda pelos métodos de Tcc (convidar, responder, cancelar).
 * Existe um convite por professor e TCC; se ele recusar ou o convite for cancelado,
 * um novo convite reaproveita o mesmo registro.
 */
@Entity
@Table(name = "convite_banca", uniqueConstraints = @UniqueConstraint(columnNames = {"tcc_id", "avaliador_id"}))
public class ConviteBanca {

    public static final int TAMANHO_MAXIMO_MOTIVO = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tcc_id")
    private Tcc tcc;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "avaliador_id")
    private ProfessorAvaliador avaliador;

    /** Quem fez o convite: o orientador (US16) ou um avaliador que já aceitou (US18). */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "convidado_por_id")
    private Usuario convidadoPor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SituacaoConvite situacao = SituacaoConvite.PENDENTE;

    @Column(nullable = false)
    private LocalDateTime dataConvite;

    private LocalDateTime dataResposta;

    /** US17 — obrigatório na recusa; só o orientador e quem convidou consultam. */
    @Column(length = TAMANHO_MAXIMO_MOTIVO)
    private String motivoRecusa;

    protected ConviteBanca() {
    }

    ConviteBanca(Tcc tcc, ProfessorAvaliador avaliador, Usuario convidadoPor, LocalDateTime momento) {
        this.tcc = tcc;
        this.avaliador = avaliador;
        this.convidadoPor = convidadoPor;
        this.dataConvite = momento;
    }

    /** Novo convite para quem tinha recusado ou teve o convite cancelado. */
    void reenviar(Usuario quemConvida, LocalDateTime momento) {
        if (situacao.ativo()) {
            throw new RegraNegocioException(avaliador.getNome() + " já foi convidado(a) para esta banca.");
        }
        this.convidadoPor = quemConvida;
        this.situacao = SituacaoConvite.PENDENTE;
        this.dataConvite = momento;
        this.dataResposta = null;
        this.motivoRecusa = null;
    }

    void aceitar(LocalDateTime momento) {
        responder(SituacaoConvite.ACEITO, momento);
    }

    void recusar(String motivo, LocalDateTime momento) {
        if (motivo == null || motivo.isBlank()) {
            throw new RegraNegocioException("Informe o motivo da recusa.");
        }
        String limpo = motivo.trim();
        if (limpo.length() > TAMANHO_MAXIMO_MOTIVO) {
            throw new RegraNegocioException("O motivo deve ter no máximo " + TAMANHO_MAXIMO_MOTIVO + " caracteres.");
        }
        responder(SituacaoConvite.RECUSADO, momento);
        this.motivoRecusa = limpo;
    }

    void cancelar(LocalDateTime momento) {
        if (situacao != SituacaoConvite.PENDENTE) {
            throw new RegraNegocioException("Só é possível cancelar um convite que ainda não foi respondido.");
        }
        this.situacao = SituacaoConvite.CANCELADO;
        this.dataResposta = momento;
    }

    private void responder(SituacaoConvite resposta, LocalDateTime momento) {
        if (situacao != SituacaoConvite.PENDENTE) {
            throw new RegraNegocioException("Este convite já foi respondido ou cancelado.");
        }
        this.situacao = resposta;
        this.dataResposta = momento;
    }

    public boolean doAvaliador(Long avaliadorId) {
        return avaliador.mesmoUsuario(avaliadorId);
    }

    public boolean isAceito() {
        return situacao == SituacaoConvite.ACEITO;
    }

    public boolean isPendente() {
        return situacao == SituacaoConvite.PENDENTE;
    }

    public Long getId() {
        return id;
    }

    public Tcc getTcc() {
        return tcc;
    }

    public ProfessorAvaliador getAvaliador() {
        return avaliador;
    }

    public Usuario getConvidadoPor() {
        return convidadoPor;
    }

    public SituacaoConvite getSituacao() {
        return situacao;
    }

    public LocalDateTime getDataConvite() {
        return dataConvite;
    }

    public LocalDateTime getDataResposta() {
        return dataResposta;
    }

    public String getMotivoRecusa() {
        return motivoRecusa;
    }
}
