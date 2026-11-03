package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.Envio;

import java.time.LocalDateTime;

public record EnvioDTO(
        Long id,
        Integer versao,
        String nomeArquivo,
        Long tamanhoBytes,
        LocalDateTime dataEnvio,
        String observacoes,
        boolean rascunho,
        RevisaoDTO revisao) {

    public static EnvioDTO de(Envio envio) {
        return new EnvioDTO(envio.getId(), envio.getVersao(), envio.getArquivo().getNomeOriginal(),
                envio.getArquivo().getTamanhoBytes(), envio.getDataEnvio(), envio.getObservacoes(),
                envio.isRascunho(), RevisaoDTO.de(envio.getRevisao()));
    }
}
