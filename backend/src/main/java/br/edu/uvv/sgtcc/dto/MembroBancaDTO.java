package br.edu.uvv.sgtcc.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Um membro da banca e o andamento da avaliação dele.
 * papel: ORIENTADOR ou AVALIADOR.
 * situacaoAvaliacao: AGUARDANDO (sem nota), REGISTRADA (nota salva, ainda aberta) ou ENCERRADA.
 * A nota e a mensagem só aparecem para o próprio membro e, depois de encerradas, para o orientador.
 */
public record MembroBancaDTO(
        Long id,
        String nome,
        String instituicao,
        String papel,
        String situacaoAvaliacao,
        BigDecimal nota,
        String mensagem,
        LocalDateTime dataEncerramento) {
}
