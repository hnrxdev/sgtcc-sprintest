package br.edu.uvv.sgtcc.domain;

/** Sprint 7 — situação do convite para compor a banca (US16 a US18). */
public enum SituacaoConvite {
    PENDENTE,
    ACEITO,
    RECUSADO,
    CANCELADO;

    /** Convite que ainda ocupa a vaga do professor na banca (não pode ser convidado de novo). */
    public boolean ativo() {
        return this == PENDENTE || this == ACEITO;
    }
}
