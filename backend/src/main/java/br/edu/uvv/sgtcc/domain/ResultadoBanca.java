package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * US21 — resultado oficial da banca: a nota final (média), a mensagem do orientador e a data da divulgação.
 * Objeto de valor: é criado uma vez, na divulgação, e não muda mais.
 */
@Embeddable
public class ResultadoBanca {

    /** Menor que a descrição do histórico (2000), porque a mensagem também fica registrada lá. */
    public static final int TAMANHO_MAXIMO_MENSAGEM = 1500;

    @Column(precision = 4, scale = 2)
    private BigDecimal notaFinal;

    @Column(length = TAMANHO_MAXIMO_MENSAGEM)
    private String mensagemFinal;

    private LocalDateTime dataDivulgacao;

    protected ResultadoBanca() {
    }

    ResultadoBanca(BigDecimal notaFinal, String mensagem, LocalDateTime momento) {
        if (mensagem == null || mensagem.isBlank()) {
            throw new RegraNegocioException("Escreva a mensagem final para o aluno.");
        }
        String limpa = mensagem.trim();
        if (limpa.length() > TAMANHO_MAXIMO_MENSAGEM) {
            throw new RegraNegocioException("A mensagem final deve ter no máximo " + TAMANHO_MAXIMO_MENSAGEM + " caracteres.");
        }
        this.notaFinal = notaFinal;
        this.mensagemFinal = limpa;
        this.dataDivulgacao = momento;
    }

    public BigDecimal getNotaFinal() {
        return notaFinal;
    }

    public String getMensagemFinal() {
        return mensagemFinal;
    }

    public LocalDateTime getDataDivulgacao() {
        return dataDivulgacao;
    }
}
