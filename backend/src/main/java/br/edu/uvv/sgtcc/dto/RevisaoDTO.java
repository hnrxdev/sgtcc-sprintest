package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.ArquivoArmazenado;
import br.edu.uvv.sgtcc.domain.ResultadoRevisao;
import br.edu.uvv.sgtcc.domain.Revisao;

import java.time.LocalDateTime;

/**
 * @param nomeArquivoRevisado documento com as anotações do orientador (null se ele não anexou)
 */
public record RevisaoDTO(
        Long id,
        ResultadoRevisao resultado,
        String parecer,
        LocalDateTime dataRevisao,
        String correcao,
        String nomeArquivoRevisado,
        Long tamanhoArquivoRevisado) {

    public static RevisaoDTO de(Revisao revisao) {
        if (revisao == null) {
            return null;
        }
        String correcao = revisao.getCorrecao() == null ? null : revisao.getCorrecao().getDescricao();
        ArquivoArmazenado arquivo = revisao.getArquivoRevisado();
        return new RevisaoDTO(revisao.getId(), revisao.getResultado(), revisao.getParecer(),
                revisao.getDataRevisao(), correcao,
                arquivo == null ? null : arquivo.getNomeOriginal(),
                arquivo == null ? null : arquivo.getTamanhoBytes());
    }
}
