package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** US17 — aceitar (true) ou recusar (false) o convite para a banca. A recusa exige o motivo. */
public record RespostaConviteRequest(
        @NotNull(message = "Informe se aceita ou recusa o convite") Boolean aceitar,
        @Size(max = 1000, message = "O motivo deve ter no máximo 1000 caracteres") String motivo) {
}
