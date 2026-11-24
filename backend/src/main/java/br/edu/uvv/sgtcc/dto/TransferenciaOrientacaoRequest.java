package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TransferenciaOrientacaoRequest(
        @NotNull @Positive Long novoOrientadorId,
        @NotBlank @Size(max = 1000) String motivo
) {
}
