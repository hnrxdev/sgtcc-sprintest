package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.NotNull;

/** US17 — aceitar (true) ou recusar (false) o convite para a banca. */
public record RespostaConviteRequest(
        @NotNull(message = "Informe se aceita ou recusa o convite") Boolean aceitar) {
}
