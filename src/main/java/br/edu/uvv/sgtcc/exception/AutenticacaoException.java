package br.edu.uvv.sgtcc.exception;

/** Login inválido ou sessão ausente (vira HTTP 401). */
public class AutenticacaoException extends RuntimeException {

    public AutenticacaoException(String mensagem) {
        super(mensagem);
    }
}
