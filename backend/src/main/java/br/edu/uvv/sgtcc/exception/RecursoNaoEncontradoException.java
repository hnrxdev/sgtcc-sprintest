package br.edu.uvv.sgtcc.exception;

/** Lançada quando o registro pedido não existe (vira HTTP 404). */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
