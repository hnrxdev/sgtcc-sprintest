package br.edu.uvv.sgtcc.controller;

import br.edu.uvv.sgtcc.dto.ArquivoDownload;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/** Constantes e utilitários compartilhados pelos controllers. */
final class Cabecalhos {

    /**
     * Identificação do usuário logado. Simplificação desta sprint: o front-end guarda
     * o id recebido no login e o envia em cada requisição. Numa próxima sprint pode ser
     * trocado por um token JWT sem mudar os serviços.
     */
    static final String USUARIO = "X-Usuario-Id";

    private Cabecalhos() {
    }

    static ResponseEntity<Resource> download(ArquivoDownload arquivo) {
        String tipo = arquivo.tipoConteudo() != null ? arquivo.tipoConteudo() : MediaType.APPLICATION_OCTET_STREAM_VALUE;
        ContentDisposition disposicao = ContentDisposition.attachment()
                .filename(arquivo.nomeArquivo(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(tipo))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
                .body(arquivo.recurso());
    }
}
