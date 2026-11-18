package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.ProfessorAvaliador;

public record AvaliadorDTO(Long id, String nome, String email, String instituicao) {

    public static AvaliadorDTO de(ProfessorAvaliador avaliador) {
        return new AvaliadorDTO(avaliador.getId(), avaliador.getNome(), avaliador.getEmail(),
                avaliador.getInstituicao());
    }
}
