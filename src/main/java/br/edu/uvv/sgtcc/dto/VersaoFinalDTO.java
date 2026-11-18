package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.SituacaoVersaoFinal;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.VersaoFinal;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public record VersaoFinalDTO(
        SituacaoVersaoFinal situacao,
        String nomeArquivo,
        Long tamanhoBytes,
        LocalDateTime dataEnvioOrientador,
        String observacoesAluno,
        LocalDateTime dataEncaminhamento,
        String observacoesOrientador,
        List<AvaliadorDTO> avaliadores) {

    public static VersaoFinalDTO de(Tcc tcc) {
        VersaoFinal versao = tcc.getVersaoFinal();
        if (versao == null) {
            return new VersaoFinalDTO(SituacaoVersaoFinal.AGUARDANDO_ENVIO, null, null, null, null, null, null,
                    List.of());
        }
        List<AvaliadorDTO> banca = versao.getAvaliadores().stream()
                .map(AvaliadorDTO::de)
                .sorted(Comparator.comparing(AvaliadorDTO::nome))
                .toList();
        return new VersaoFinalDTO(versao.getSituacao(), versao.getArquivo().getNomeOriginal(),
                versao.getArquivo().getTamanhoBytes(), versao.getDataEnvioOrientador(),
                versao.getObservacoesAluno(), versao.getDataEncaminhamento(), versao.getObservacoesOrientador(),
                banca);
    }
}
