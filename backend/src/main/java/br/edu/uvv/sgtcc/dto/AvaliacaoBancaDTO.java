package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.AvaliacaoBanca;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A avaliação do próprio usuário logado (US19 e US20). */
public record AvaliacaoBancaDTO(
        BigDecimal nota,
        String mensagem,
        LocalDateTime dataRegistro,
        boolean encerrada,
        LocalDateTime dataEncerramento) {

    public static AvaliacaoBancaDTO de(AvaliacaoBanca avaliacao) {
        return new AvaliacaoBancaDTO(avaliacao.getNota(), avaliacao.getMensagem(), avaliacao.getDataRegistro(),
                avaliacao.isEncerrada(), avaliacao.getDataEncerramento());
    }
}
