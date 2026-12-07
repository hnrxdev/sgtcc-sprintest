package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.ConviteBanca;
import br.edu.uvv.sgtcc.domain.SituacaoConvite;

import java.time.LocalDateTime;

/** O motivo da recusa só vai para o orientador e para quem fez o convite. */
public record ConviteBancaDTO(
        Long id,
        AvaliadorDTO avaliador,
        SituacaoConvite situacao,
        String convidadoPor,
        LocalDateTime dataConvite,
        LocalDateTime dataResposta,
        String motivoRecusa) {

    public static ConviteBancaDTO de(ConviteBanca convite, boolean comMotivo) {
        return new ConviteBancaDTO(convite.getId(), AvaliadorDTO.de(convite.getAvaliador()), convite.getSituacao(),
                convite.getConvidadoPor().getNome(), convite.getDataConvite(), convite.getDataResposta(),
                comMotivo ? convite.getMotivoRecusa() : null);
    }
}
