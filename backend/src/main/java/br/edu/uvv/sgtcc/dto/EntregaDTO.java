package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.Entrega;
import br.edu.uvv.sgtcc.domain.SituacaoEntrega;

import java.time.LocalDate;
import java.util.List;

/**
 * @param numero   posição da entrega no TCC (1, 2, 3...), como na tabela do protótipo
 * @param rascunho só é preenchido para o próprio aluno; o orientador não vê rascunhos
 */
public record EntregaDTO(
        Long id,
        int numero,
        String titulo,
        String descricao,
        LocalDate prazo,
        SituacaoEntrega situacao,
        boolean atrasada,
        List<EnvioDTO> envios,
        EnvioDTO rascunho) {

    public static EntregaDTO de(Entrega entrega, int numero, LocalDate hoje, boolean incluirRascunho) {
        EnvioDTO rascunho = incluirRascunho ? entrega.getRascunho().map(EnvioDTO::de).orElse(null) : null;
        return new EntregaDTO(entrega.getId(), numero, entrega.getTitulo(), entrega.getDescricao(),
                entrega.getPrazo(), entrega.getSituacao(), entrega.isAtrasada(hoje),
                entrega.getEnviosOficiais().stream().map(EnvioDTO::de).toList(), rascunho);
    }
}
