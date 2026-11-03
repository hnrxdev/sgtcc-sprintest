package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Sprint 4 — US03: dados para o orientador solicitar uma entrega. */
public record SolicitacaoEntregaRequest(
        @NotBlank(message = "Informe o título da entrega") @Size(max = 255, message = "Título muito longo") String titulo,
        @Size(max = 1000, message = "Descrição muito longa") String descricao,
        @NotNull(message = "Informe o prazo da entrega") LocalDate prazo) {
}
