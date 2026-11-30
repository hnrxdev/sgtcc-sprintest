package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.ConviteBanca;
import br.edu.uvv.sgtcc.domain.SituacaoConvite;

import java.time.LocalDateTime;

public record ConviteBancaDTO(
        Long id,
        AvaliadorDTO avaliador,
        SituacaoConvite situacao,
        String convidadoPor,
        LocalDateTime dataConvite,
        LocalDateTime dataResposta) {

    public static ConviteBancaDTO de(ConviteBanca convite) {
        return new ConviteBancaDTO(convite.getId(), AvaliadorDTO.de(convite.getAvaliador()), convite.getSituacao(),
                convite.getConvidadoPor().getNome(), convite.getDataConvite(), convite.getDataResposta());
    }
}
