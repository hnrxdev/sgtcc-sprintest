package br.edu.uvv.sgtcc.controller;

import br.edu.uvv.sgtcc.domain.AcaoEnvio;
import br.edu.uvv.sgtcc.dto.EntregaDTO;
import br.edu.uvv.sgtcc.service.EntregaService;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class EntregaController {

    private final EntregaService entregaService;

    public EntregaController(EntregaService entregaService) {
        this.entregaService = entregaService;
    }

    /**
     * US05 — Aluno realizar uma entrega.
     * acao=RASCUNHO guarda o arquivo; acao=REVISAO sinaliza que está pronta para revisão.
     */
    @PostMapping(value = "/api/entregas/{entregaId}/envios", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EntregaDTO enviar(@PathVariable Long entregaId,
                             @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                             @RequestParam(value = "arquivo", required = false) MultipartFile arquivo,
                             @RequestParam(value = "observacoes", required = false) String observacoes,
                             @RequestParam(value = "acao", defaultValue = "REVISAO") AcaoEnvio acao) {
        return entregaService.enviar(entregaId, usuarioId, arquivo, observacoes, acao);
    }

    @GetMapping("/api/envios/{envioId}/arquivo")
    public ResponseEntity<Resource> baixar(@PathVariable Long envioId,
                                           @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return Cabecalhos.download(entregaService.baixarArquivo(envioId, usuarioId));
    }
}
