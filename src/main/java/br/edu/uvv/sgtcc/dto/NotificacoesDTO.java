package br.edu.uvv.sgtcc.dto;

import java.util.List;

public record NotificacoesDTO(long naoLidas, List<NotificacaoDTO> itens) {
}
