package br.edu.uvv.sgtcc.domain;

/**
 * Ciclo de vida de uma entrega:
 * <pre>
 * PENDENTE ──envio──▶ EM_REVISAO ──aprovada──▶ CONCLUIDA
 *                        │   ▲
 *         correção pedida│   │reenvio
 *                        ▼   │
 *                CORRECAO_SOLICITADA
 * </pre>
 */
public enum SituacaoEntrega {
    PENDENTE,
    EM_REVISAO,
    CORRECAO_SOLICITADA,
    CONCLUIDA;

    /** O aluno só pode enviar arquivo quando a entrega está aguardando material dele. */
    public boolean permiteEnvio() {
        return this == PENDENTE || this == CORRECAO_SOLICITADA;
    }

    /** O orientador só revisa o que foi enviado e ainda não foi revisado. */
    public boolean permiteRevisao() {
        return this == EM_REVISAO;
    }
}
