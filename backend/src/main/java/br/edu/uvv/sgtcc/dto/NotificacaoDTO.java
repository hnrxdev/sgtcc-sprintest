package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.Notificacao;
import br.edu.uvv.sgtcc.domain.TipoEvento;

import java.time.LocalDateTime;

public record NotificacaoDTO(Long id, String mensagem, Long tccId, LocalDateTime dataHora, boolean lida,
                             TipoEvento tipoEvento) {

    public static NotificacaoDTO de(Notificacao notificacao) {
        return new NotificacaoDTO(notificacao.getId(), notificacao.getMensagem(), notificacao.getTccId(),
                notificacao.getDataHora(), notificacao.isLida(), notificacao.getTipoEvento());
    }
}
