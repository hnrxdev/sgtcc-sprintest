package br.edu.uvv.sgtcc.dto;

import org.springframework.core.io.Resource;

public record ArquivoDownload(Resource recurso, String nomeArquivo, String tipoConteudo) {
}
