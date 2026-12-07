package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** US19 — data e horário da apresentação do TCC. */
public record AgendamentoApresentacaoRequest(
        @NotNull(message = "Informe a data e o horário da apresentação") LocalDateTime dataHora) {
}
