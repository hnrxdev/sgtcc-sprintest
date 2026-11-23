package br.edu.uvv.sgtcc.domain;

/** Tipos de evento registrados no histórico do TCC. */
public enum TipoEvento {
    TCC_CADASTRADO,
    ENTREGA_SOLICITADA,
    ENTREGA_ENVIADA,
    REVISAO_APROVADA,
    CORRECAO_SOLICITADA,
    VERSAO_FINAL_ENVIADA,
    VERSAO_FINAL_ENCAMINHADA,
    // Sprint 5 — US01 Gerenciar TCC
    TEMA_ALTERADO,
    TCC_CONCLUIDO,
    TCC_REPROVADO,
    TCC_REABERTO,
    ORIENTACAO_TRANSFERIDA
}
