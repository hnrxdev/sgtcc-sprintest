package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** US21 — mensagem final do orientador para o aluno; a nota é calculada pelo sistema. */
public record ResultadoBancaRequest(
        @NotBlank(message = "Escreva a mensagem final para o aluno")
        @Size(max = 1500, message = "A mensagem final deve ter no máximo 1500 caracteres") String mensagem) {
}
