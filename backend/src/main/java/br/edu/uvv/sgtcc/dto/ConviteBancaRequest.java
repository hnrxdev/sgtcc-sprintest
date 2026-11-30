package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** US16 e US18 — professores avaliadores convidados para a banca. */
public record ConviteBancaRequest(
        @NotEmpty(message = "Selecione ao menos um professor avaliador para convidar") List<Long> avaliadoresIds) {
}
