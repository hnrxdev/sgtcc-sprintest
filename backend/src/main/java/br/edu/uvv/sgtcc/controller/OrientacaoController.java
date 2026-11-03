package br.edu.uvv.sgtcc.controller;

import br.edu.uvv.sgtcc.domain.ResultadoRevisao;
import br.edu.uvv.sgtcc.dto.EntregaDTO;
import br.edu.uvv.sgtcc.dto.SolicitacaoEntregaRequest;
import br.edu.uvv.sgtcc.service.OrientacaoService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Sprint 4 — endpoints usados pelo professor orientador. */
@RestController
public class OrientacaoController {

    private final OrientacaoService orientacaoService;

    public OrientacaoController(OrientacaoService orientacaoService) {
        this.orientacaoService = orientacaoService;
    }

    /** US03 — Professor solicita uma entrega ao aluno. */
    @PostMapping("/api/tccs/{tccId}/entregas")
    @ResponseStatus(HttpStatus.CREATED)
    public EntregaDTO solicitarEntrega(@PathVariable Long tccId,
                                       @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                                       @Valid @RequestBody SolicitacaoEntregaRequest request) {
        return orientacaoService.solicitarEntrega(tccId, usuarioId, request);
    }

    /**
     * US06 / US07 / US09 — Professor revisa a entrega.
     * resultado=APROVADO conclui a entrega; resultado=CORRECAO_NECESSARIA exige "correcoes".
     * "documento" (opcional) é o arquivo com as anotações do orientador.
     */
    @PostMapping(value = "/api/entregas/{entregaId}/revisao", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EntregaDTO revisar(@PathVariable Long entregaId,
                              @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                              @RequestParam("resultado") ResultadoRevisao resultado,
                              @RequestParam(value = "parecer", required = false) String parecer,
                              @RequestParam(value = "correcoes", required = false) String correcoes,
                              @RequestParam(value = "documento", required = false) MultipartFile documento) {
        return orientacaoService.revisarEntrega(entregaId, usuarioId, resultado, parecer, correcoes, documento);
    }

    /** "Ver documento revisado" — disponível para o aluno e para o orientador. */
    @GetMapping("/api/revisoes/{revisaoId}/documento")
    public ResponseEntity<Resource> baixarDocumentoRevisado(@PathVariable Long revisaoId,
                                                            @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return Cabecalhos.download(orientacaoService.baixarDocumentoRevisado(revisaoId, usuarioId));
    }
}
