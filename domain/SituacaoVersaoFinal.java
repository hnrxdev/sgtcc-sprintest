package br.edu.uvv.sgtcc.domain;

public enum SituacaoVersaoFinal {
    /** O aluno ainda não enviou a versão final (não existe registro de VersaoFinal). */
    AGUARDANDO_ENVIO,
    /** O aluno enviou a versão final para o orientador. */
    ENVIADA_AO_ORIENTADOR,
    /** O orientador encaminhou a versão final para a banca avaliadora. */
    ENCAMINHADA_BANCA
}
