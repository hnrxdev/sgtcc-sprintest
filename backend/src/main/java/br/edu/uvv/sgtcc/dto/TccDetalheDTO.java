package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.Entrega;
import br.edu.uvv.sgtcc.domain.SituacaoTcc;
import br.edu.uvv.sgtcc.domain.Tcc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public record TccDetalheDTO(
        Long id,
        String tema,
        LocalDate dataInicio,
        SituacaoTcc situacao,
        UsuarioDTO aluno,
        UsuarioDTO orientador,
        List<EntregaDTO> entregas,
        VersaoFinalDTO versaoFinal,
        boolean avaliacaoBancaConcluida,
        LocalDateTime dataApresentacao,
        ResultadoBancaDTO resultado) {

    public static TccDetalheDTO de(Tcc tcc, LocalDate hoje, boolean incluirRascunhos) {
        List<Entrega> entregas = tcc.getEntregas();
        List<EntregaDTO> entregasDTO = new ArrayList<>();
        for (int i = 0; i < entregas.size(); i++) {
            entregasDTO.add(EntregaDTO.de(entregas.get(i), i + 1, hoje, incluirRascunhos));
        }
        return new TccDetalheDTO(tcc.getId(), tcc.getTema(), tcc.getDataInicio(), tcc.getSituacao(),
                UsuarioDTO.de(tcc.getAluno()), UsuarioDTO.de(tcc.getOrientador()), entregasDTO,
                VersaoFinalDTO.de(tcc), tcc.isAvaliacaoDaBancaConcluida(), tcc.getDataApresentacao(),
                tcc.getResultado().map(ResultadoBancaDTO::de).orElse(null));
    }
}
