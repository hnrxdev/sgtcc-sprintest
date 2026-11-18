package br.edu.uvv.sgtcc.exception;

/** Lançada quando uma operação viola uma regra do domínio (vira HTTP 422). */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
