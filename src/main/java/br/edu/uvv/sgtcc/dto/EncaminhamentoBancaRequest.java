package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record EncaminhamentoBancaRequest(
        @NotEmpty(message = "Selecione ao menos um professor avaliador") List<Long> avaliadoresIds,
        @Size(max = 2000, message = "Observações muito longas") String observacoes) {
}
