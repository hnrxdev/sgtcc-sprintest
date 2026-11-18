package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.Tcc;

import java.time.LocalDateTime;
import java.util.List;

/** Versão final que chegou para um professor avaliador (banca). */
public record TrabalhoRecebidoDTO(
        Long tccId,
        String tema,
        String aluno,
        String curso,
        String orientador,
        LocalDateTime dataEncaminhamento,
        String nomeArquivo,
        String observacoesOrientador,
        List<AvaliadorDTO> banca) {

    public static TrabalhoRecebidoDTO de(Tcc tcc) {
        VersaoFinalDTO versao = VersaoFinalDTO.de(tcc);
        return new TrabalhoRecebidoDTO(tcc.getId(), tcc.getTema(), tcc.getAluno().getNome(),
                tcc.getAluno().getCurso(), tcc.getOrientador().getNome(), versao.dataEncaminhamento(),
                versao.nomeArquivo(), versao.observacoesOrientador(), versao.avaliadores());
    }
}
