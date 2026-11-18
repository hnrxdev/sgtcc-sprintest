package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.SituacaoTcc;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Sprint 5 — US01: o orientador edita o tema e/ou a situação do TCC.
 *
 * @param motivo obrigatório para cancelar ou reabrir; opcional para concluir
 */
public record EdicaoTccRequest(
        @NotBlank(message = "Informe o tema do TCC") @Size(max = 300, message = "O tema deve ter no máximo 300 caracteres") String tema,
        @NotNull(message = "Informe a situação do TCC") SituacaoTcc situacao,
        @Size(max = 1000, message = "Motivo muito longo") String motivo) {
}
