package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.RegistroHistorico;
import br.edu.uvv.sgtcc.domain.TipoEvento;

import java.time.LocalDateTime;

public record HistoricoDTO(Long id, TipoEvento tipo, String descricao, String autor, LocalDateTime dataHora) {

    public static HistoricoDTO de(RegistroHistorico registro) {
        return new HistoricoDTO(registro.getId(), registro.getTipoEvento(), registro.getDescricao(),
                registro.getAutor(), registro.getDataHora());
    }
}
