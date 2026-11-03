package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CadastroAlunoRequest(
        @NotBlank(message = "Informe o nome completo") String nome,
        @NotBlank(message = "Informe a matrícula") String matricula,
        @Pattern(regexp = "^$|\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}", message = "CPF inválido") String cpf,
        @Past(message = "Data de nascimento inválida") LocalDate dataNascimento,
        @NotBlank(message = "Informe o curso") String curso,
        @NotBlank(message = "Informe o e-mail acadêmico") @Email(message = "E-mail inválido") String email,
        @NotBlank(message = "Informe uma senha") @Size(min = 6, message = "A senha deve ter ao menos 6 caracteres") String senha) {
}
