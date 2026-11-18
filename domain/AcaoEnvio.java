package br.edu.uvv.sgtcc.domain;

/** O que o aluno quer fazer ao submeter um arquivo na tela "Nova Entrega". */
public enum AcaoEnvio {
    /** Guarda o arquivo sem avisar o orientador (botão "Salvar como Rascunho"). */
    RASCUNHO,
    /** Sinaliza que a entrega está pronta para revisão (botão "Enviar para Revisão"). */
    REVISAO
}
