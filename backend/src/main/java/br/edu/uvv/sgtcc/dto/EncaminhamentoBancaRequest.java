package br.edu.uvv.sgtcc.dto;

import jakarta.validation.constraints.Size;

/** US14 — a banca vem dos convites aceitos (Sprint 7); o orientador só informa as observações. */
public record EncaminhamentoBancaRequest(
        @Size(max = 2000, message = "Observações muito longas") String observacoes) {
}
