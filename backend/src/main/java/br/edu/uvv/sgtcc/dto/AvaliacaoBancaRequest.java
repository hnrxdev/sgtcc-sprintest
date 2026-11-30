package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** US19 — nota (0 a 10) e mensagem da avaliação do membro da banca. */
public record AvaliacaoBancaRequest(
        @NotNull(message = "Informe a nota do TCC")
        @DecimalMin(value = "0", message = "A nota deve estar entre 0 e 10")
        @DecimalMax(value = "10", message = "A nota deve estar entre 0 e 10") BigDecimal nota,
        @NotBlank(message = "Escreva a mensagem da avaliação")
        @Size(max = 2000, message = "A mensagem deve ter no máximo 2000 caracteres") String mensagem) {
}
