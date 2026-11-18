package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Sprint 5 — US01: dados para o orientador cadastrar o TCC de um aluno. */
public record CadastroTccRequest(
        @NotNull(message = "Selecione o aluno") Long alunoId,
        @NotBlank(message = "Informe o tema do TCC") @Size(max = 300, message = "O tema deve ter no máximo 300 caracteres") String tema,
        @NotNull(message = "Informe a data de início") LocalDate dataInicio) {
}
