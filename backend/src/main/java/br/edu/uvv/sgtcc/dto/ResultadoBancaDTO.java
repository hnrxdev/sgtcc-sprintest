package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.ResultadoBanca;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** US21 — tudo o que o aluno recebe da banca: a nota final e a mensagem do orientador. */
public record ResultadoBancaDTO(BigDecimal notaFinal, String mensagem, LocalDateTime dataDivulgacao) {

    public static ResultadoBancaDTO de(ResultadoBanca resultado) {
        return new ResultadoBancaDTO(resultado.getNotaFinal(), resultado.getMensagemFinal(),
                resultado.getDataDivulgacao());
    }
}
