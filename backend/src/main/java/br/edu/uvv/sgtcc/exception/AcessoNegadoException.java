package br.edu.uvv.sgtcc.exception;

/** Lançada quando o usuário logado não tem permissão para a operação (vira HTTP 403). */
public class AcessoNegadoException extends RuntimeException {

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
